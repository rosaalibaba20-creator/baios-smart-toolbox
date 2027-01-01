package ir.baios.toolbox.roomcalendar

import ir.baios.toolbox.ui.AuroraPalette

import ir.baios.toolbox.nava.GlassScreen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.calendar.JalaliMonthCalendar
import android.content.Intent
import ir.baios.toolbox.reminders.RoomReminderOps
import ir.baios.toolbox.reminders.RoomRemindersActivity
import ir.baios.toolbox.today.PlanMyDayActivity
import ir.baios.toolbox.week.MyWeekActivity
import ir.baios.toolbox.lifeorbit.PrayerTimes
import ir.baios.toolbox.reminders.RoomReminder
import ir.baios.toolbox.reminders.RoomReminderStore
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.AppRoomOps
import ir.baios.toolbox.rooms.LocalRoomStateStore
import ir.baios.toolbox.rooms.ROOM_BUSINESS_ENTRY_MESSAGE
import ir.baios.toolbox.rooms.ROOM_DONT_SHOW_AGAIN_LABEL
import ir.baios.toolbox.rooms.RoomState

private val RcalBg = AuroraPalette.Ink
private val RcalCard = AuroraPalette.ReadingPanel
private val RcalDeep = AuroraPalette.Inset
private val RcalGold = AuroraPalette.Lime
private val RcalSoftText = AuroraPalette.Text

/**
 * Room-isolated Solar Hijri (شمسی) calendar screen.
 * Each space («زندگی هوشمند» / «کسب‌وکار هوشمند») shows strictly its own events.
 * Business events remain hidden until the business room is activated inside the app.
 */
class RoomCalendarActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val requestedRoom = intent?.getStringExtra(EXTRA_ROOM_ID)?.let { AppRoom.fromId(it) }
        val programMode = intent?.getBooleanExtra(EXTRA_PROGRAM, false) == true
        setContent {
            GlassScreen {
                RoomCalendarScreen(
                    context = this,
                    requestedRoom = requestedRoom,
                    programMode = programMode,
                    onBack = { finish() }
                )
            }
        }
    }

    companion object {
        const val EXTRA_ROOM_ID = "ir.baios.toolbox.extra.CALENDAR_ROOM_ID"

        /** برنامه page: marked Jalali calendar on top, program content below. */
        const val EXTRA_PROGRAM = "ir.baios.toolbox.extra.PROGRAM_PAGE"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoomCalendarScreen(
    context: android.content.Context,
    requestedRoom: AppRoom?,
    programMode: Boolean = false,
    onBack: () -> Unit
) {
    val store = remember { RoomCalendarStore.fromContext(context) }
    val todayJalali = remember { RoomCalendarOps.todayJalali() }
    var roomState by remember { mutableStateOf(LocalRoomStateStore.load(context)) }
    var currentRoom by remember {
        mutableStateOf(RoomCalendarOps.resolveVisibleRoom(roomState, requestedRoom))
    }
    var events by remember(currentRoom) { mutableStateOf(store.events(currentRoom)) }
    val reminderStore = remember { RoomReminderStore.fromContext(context) }
    var reminders by remember(currentRoom) { mutableStateOf(reminderStore.reminders(currentRoom)) }
    var viewYear by remember { mutableStateOf(todayJalali.year) }
    var viewMonth by remember { mutableStateOf(todayJalali.month) }
    var selectedDate by remember { mutableStateOf(todayJalali) }

    var titleInput by remember { mutableStateOf("") }
    var dateInput by remember { mutableStateOf(todayJalali.formatNumericFa()) }
    var timeInput by remember { mutableStateOf("۱۰:۰۰ تا ۱۱:۰۰") }
    var noteInput by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }

    var eventSheetOpen by remember { mutableStateOf(false) }
    var remindersOpen by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<RoomCalendarEvent?>(null) }
    var occasionsOpen by remember { mutableStateOf(false) }
    var prayerOpen by remember { mutableStateOf(false) }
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
        events = store.events(target)
        reminders = reminderStore.reminders(target)
        feedback = null
        if (shouldShowNotice) {
            dontShowAgain = false
            showBusinessNotice = true
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = RcalGold,
        unfocusedBorderColor = RcalSoftText.copy(alpha = 0.6f),
        focusedLabelColor = RcalGold,
        unfocusedLabelColor = RcalSoftText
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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(16.dp))
                        .background(RcalCard)
                        .border(1.dp, RcalGold.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .semantics { contentDescription = "بازگشت"; role = Role.Button }
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) { Text("›", fontSize = 30.sp, color = Color.White) }
                Column(Modifier.weight(1f)) {
                    Text("بایوس • مدار زمان", fontSize = 11.sp, color = Color(0xFF70E2CC))
                    Text(
                        if (programMode) "برنامه" else "تقویم هوشمند",
                        fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, color = Color.White
                    )
                    if (programMode) Text("تقویم هوشمند", fontSize = 12.sp, color = RcalSoftText)
                }
            }
            Row(
                Modifier.fillMaxWidth().height(102.dp).clip(RoundedCornerShape(24.dp))
                    .background(RcalCard)
                    .border(1.dp, Color(0xFF70E2CC).copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CalendarOrbitMark(Modifier.size(width = 108.dp, height = 74.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("امروز", fontSize = 11.sp, color = Color(0xFFFFD580))
                    Text(
                        "${JalaliMonthCalendar.weekdayNameFa(todayJalali)}، ${todayJalali.formatLongFa()}",
                        fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = Color.White
                    )
                    Text("روزت را خودت بساز", fontSize = 12.sp, color = RcalSoftText)
                }
            }

            if (roomState.businessActivated) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(RcalDeep)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppRoom.entries.forEach { room ->
                        val selected = currentRoom == room
                        Box(
                            Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) RcalGold else Color.Transparent)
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
                                color = if (selected) RcalBg else Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RcalDeep,
                    border = BorderStroke(1.dp, RcalGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }


            // Month grid: registered reminders are marked on their days
            // (repeating ones on every occurrence) and the selected day
            // lists its reminders and events below the grid.
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = RcalCard),
                border = BorderStroke(1.dp, RcalGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = {
                            if (viewMonth == 1) { viewMonth = 12; viewYear -= 1 } else viewMonth -= 1
                        }) { Text("›", color = RcalGold, fontSize = 28.sp) }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${JalaliCalendar.monthNamesFa[viewMonth - 1]} " +
                                    RoomCalendarOps.toPersianDigits(viewYear.toString()),
                                fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Color.White
                            )
                            Text("تقویم شمسی", fontSize = 11.sp, color = RcalSoftText)
                        }
                        TextButton(onClick = {
                            if (viewMonth == 12) { viewMonth = 1; viewYear += 1 } else viewMonth += 1
                        }) { Text("‹", color = RcalGold, fontSize = 28.sp) }
                    }
                    Row(Modifier.fillMaxWidth()) {
                        JalaliMonthCalendar.weekdayNamesFa.forEach { name ->
                            Text(
                                name.take(1),
                                fontSize = 11.sp,
                                color = RcalSoftText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    val firstWeekday = JalaliMonthCalendar.weekdayIndex(
                        JalaliDate(viewYear, viewMonth, 1)
                    )
                    val daysInMonth = JalaliCalendar.daysInMonth(viewYear, viewMonth)
                    val cells = firstWeekday + daysInMonth
                    val rows = (cells + 6) / 7
                    for (row in 0 until rows) {
                        Row(Modifier.fillMaxWidth()) {
                            for (col in 0 until 7) {
                                val day = row * 7 + col - firstWeekday + 1
                                if (day !in 1..daysInMonth) {
                                    Box(Modifier.weight(1f).height(48.dp))
                                } else {
                                    val date = JalaliDate(viewYear, viewMonth, day)
                                    val dayReminders = RoomReminderOps.remindersOn(
                                        reminders, currentRoom, date
                                    )
                                    val dayEvents = RoomCalendarOps.eventsForDate(
                                        events, currentRoom, date
                                    )
                                    val selected = date == selectedDate
                                    val isToday = date == todayJalali
                                    // جمعه‌ها و تعطیل‌های رسمی: عدد قرمز و پررنگ
                                    val isHoliday = JalaliMonthCalendar.isHoliday(date)
                                    Column(
                                        Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .border(if (isToday && !selected) 1.dp else 0.dp, if (isToday && !selected) Color(0xFFFFD580) else Color.Transparent, RoundedCornerShape(13.dp))
                                            .background(
                                                if (selected) RcalGold
                                                else if (isToday) RcalGold.copy(alpha = 0.22f)
                                                else Color.Transparent
                                            )
                                            .semantics {
                                                contentDescription = date.formatLongFa() +
                                                    (if (isHoliday) "، تعطیل" else "") +
                                                    (if (dayReminders.isNotEmpty()) {
                                                        "، " + RoomCalendarOps.toPersianDigits(
                                                            dayReminders.size.toString()
                                                        ) + " یادآور"
                                                    } else "") +
                                                    if (dayEvents.isNotEmpty()) {
                                                        "، " + RoomCalendarOps.toPersianDigits(
                                                            dayEvents.size.toString()
                                                        ) + " رویداد"
                                                    } else ""
                                                role = Role.Tab
                                                this.selected = selected
                                            }
                                            .clickable { selectedDate = date }
                                            .padding(vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            RoomCalendarOps.toPersianDigits(day.toString()),
                                            fontSize = 14.sp,
                                            fontWeight = if (selected || isToday || isHoliday) {
                                                FontWeight.Bold
                                            } else FontWeight.Medium,
                                            color = when {
                                                selected -> RcalBg
                                                isHoliday -> Color(0xFFFF6B6B)
                                                else -> Color.White
                                            }
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            dayReminders.take(3).forEach { item ->
                                                Box(
                                                    Modifier.size(6.dp).clip(CircleShape)
                                                        .background(
                                                            Color(
                                                                RoomReminderOps
                                                                    .reminderColorHex(item)
                                                            )
                                                        )
                                                )
                                            }
                                            if (dayEvents.isNotEmpty()) {
                                                Box(
                                                    Modifier.size(6.dp).clip(CircleShape)
                                                        .background(
                                                            if (selected) RcalBg else Color(0xFF70E2CC)
                                                        )
                                                )
                                            }
                                            if (dayReminders.size > 3) {
                                                Text("+" + RoomCalendarOps.toPersianDigits((dayReminders.size - 3).toString()), fontSize = 9.sp, color = if (selected) RcalBg else RcalSoftText)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("● رویداد   ● یادآور   ● جمعه", fontSize = 11.sp, color = RcalSoftText)
                        TextButton(onClick = {
                            viewYear = todayJalali.year; viewMonth = todayJalali.month; selectedDate = todayJalali
                        }) { Text("امروز", color = RcalGold, fontWeight = FontWeight.Bold) }
                    }
                    val selectedReminders = RoomReminderOps.remindersOn(
                        reminders, currentRoom, selectedDate
                    )
                    val selectedEvents = RoomCalendarOps.eventsForDate(
                        events, currentRoom, selectedDate
                    )
                    Text(
                        "${JalaliMonthCalendar.weekdayNameFa(selectedDate)} ${selectedDate.formatLongFa()}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = RcalGold
                    )
                    if (selectedReminders.isEmpty() && selectedEvents.isEmpty()) {
                        Text(
                            "این روز خالی است؛ یک رویداد یا یادآور بساز.",
                            fontSize = 12.sp,
                            color = RcalSoftText
                        )
                    }
                    selectedReminders.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = RcalDeep,
                            border = BorderStroke(1.dp, RcalGold.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ReminderColorDot(item)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = RcalGold
                                ) {
                                    Text(
                                        "⏰ ${item.timeLabel}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RcalBg,
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp, vertical = 4.dp
                                        )
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        item.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        "یادآور • ${item.repeatLabelFa}" +
                                            (item.endJalaliDate?.let {
                                                " تا ${it.formatLongFa()}"
                                            } ?: ""),
                                        fontSize = 11.sp,
                                        color = RcalSoftText
                                    )
                                }
                            }
                        }
                    }
                    selectedEvents.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = RcalDeep,
                            border = BorderStroke(1.dp, RcalSoftText.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = RcalGold.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        item.timeRange,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RcalGold,
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp, vertical = 4.dp
                                        )
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        item.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    if (item.note.isNotBlank()) {
                                        Text(item.note, fontSize = 11.sp, color = RcalSoftText)
                                    }
                                }
                            }
                        }
                    }
                }
            }


            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { dateInput = selectedDate.formatNumericFa(); feedback = null; eventSheetOpen = true },
                    colors = ButtonDefaults.buttonColors(containerColor = RcalGold),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text("+  رویداد جدید", color = RcalBg, fontWeight = FontWeight.ExtraBold) }
                OutlinedButton(
                    onClick = {
                        context.startActivity(
                            Intent(context, RoomRemindersActivity::class.java)
                                .putExtra(RoomRemindersActivity.EXTRA_ROOM_ID, currentRoom.id)
                        )
                    },
                    border = BorderStroke(1.dp, RcalGold.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text("یادآور هوشمند  ◷", color = Color.White, fontWeight = FontWeight.Bold) }
            }

            // مناسبت‌ها و اوقات شرعی: منوهای بازشونده پویا زیر تقویم.
            ExpandableCalendarMenu(
                title = "مناسبت‌های تقویم",
                subtitle = "${JalaliCalendar.monthNamesFa[viewMonth - 1]} " +
                    RoomCalendarOps.toPersianDigits(viewYear.toString()),
                open = occasionsOpen,
                onToggle = { occasionsOpen = !occasionsOpen }
            ) {
                val occasions = JalaliMonthCalendar.occasionsOfMonth(viewYear, viewMonth)
                if (occasions.isEmpty()) {
                    Text("این ماه مناسبت ثبت‌شده‌ای ندارد.", fontSize = 12.sp, color = RcalSoftText)
                }
                occasions.forEach { occasion ->
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            selectedDate = JalaliDate(viewYear, viewMonth, occasion.day)
                        }.padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            Modifier.size(8.dp).clip(RoundedCornerShape(2.dp))
                                .background(if (occasion.isHoliday) Color(0xFFFF6B6B) else RcalGold)
                        )
                        Text(
                            "${RoomCalendarOps.toPersianDigits(occasion.day.toString())} " +
                                "${JalaliCalendar.monthNamesFa[viewMonth - 1]} — ${occasion.titleFa}" +
                                if (occasion.isHoliday) " (تعطیل)" else "",
                            fontSize = 13.sp,
                            fontWeight = if (occasion.isHoliday) FontWeight.Bold else FontWeight.Normal,
                            color = if (occasion.isHoliday) Color(0xFFFFB4B4) else Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Text(
                    "جمعه‌ها و تعطیل‌های رسمی قرمزند؛ مناسبت‌های قمری ممکن است یک روز تفاوت داشته باشند.",
                    fontSize = 11.sp, color = RcalSoftText
                )
            }
            ExpandableCalendarMenu(
                title = "اوقات شرعی همدان",
                subtitle = "${JalaliMonthCalendar.weekdayNameFa(selectedDate)} ${selectedDate.formatLongFa()}",
                open = prayerOpen,
                onToggle = { prayerOpen = !prayerOpen }
            ) {
                val (gy, gm, gd) = JalaliMonthCalendar.toGregorian(selectedDate)
                val prayer = PrayerTimes.compute(gy, gm, gd, PrayerTimes.cities.first())
                prayer.rowsFa().forEach { (label, time) ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, fontSize = 13.sp, color = Color.White)
                        Text(time, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = RcalGold)
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { context.startActivity(Intent(context, PlanMyDayActivity::class.java)) },
                    border = BorderStroke(1.dp, RcalGold.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text("امروزم را بچین", color = Color.White, fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = { context.startActivity(Intent(context, MyWeekActivity::class.java)) },
                    border = BorderStroke(1.dp, RcalGold.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text("هفته من", color = Color.White, fontWeight = FontWeight.Bold) }
            }
            ExpandableCalendarMenu(
                title = "همه یادآورها",
                subtitle = RoomCalendarOps.toPersianDigits(reminders.size.toString()) + " یادآور",
                open = remindersOpen,
                onToggle = { remindersOpen = !remindersOpen }
            ) {
                if (reminders.isEmpty()) {
                    Text("هنوز یادآوری ثبت نشده است؛ مثلاً بگو «یک روز در میان ساعت ۸ صبح ورزش کنم».",
                        fontSize = 12.sp, color = RcalSoftText)
                }
                reminders.forEach { item ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ReminderColorDot(item)
                        Text(item.timeLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFD580))
                        Column(Modifier.weight(1f)) {
                            Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("یادآور • ${item.repeatLabelFa}", fontSize = 11.sp, color = RcalSoftText)
                        }
                    }
                }
            }

            if (events.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RcalCard,
                    border = BorderStroke(1.dp, RcalGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "هنوز رویدادی در تقویم شمسی «${currentRoom.titleFa}» ثبت نشده است.",
                        color = RcalSoftText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                events.forEach { item ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = RcalCard),
                        border = BorderStroke(1.dp, RcalGold.copy(alpha = 0.45f)),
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
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = RcalGold.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        item.roomLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RcalGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                "تاریخ شمسی: ${item.dateLongFa} (${item.dateNumericFa}) • ساعت ${item.timeRange}",
                                fontSize = 12.sp,
                                color = RcalSoftText
                            )
                            if (item.note.isNotBlank()) {
                                Text(item.note, fontSize = 12.sp, color = Color(0xFFC5DBD2))
                            }
                            OutlinedButton(
                                onClick = { pendingDelete = item },
                                border = BorderStroke(1.dp, Color(0xFFE57373)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("حذف رویداد", color = Color(0xFFFFB4B4), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (eventSheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { eventSheetOpen = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = RcalCard
        ) {
            Column(
                Modifier.fillMaxWidth().safeDrawingPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "رویداد جدید",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = RcalGold
                )
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("عنوان رویداد") },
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
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = timeInput,
                        onValueChange = { timeInput = it },
                        label = { Text("ساعت") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("توضیح کوتاه (اختیاری)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val created = store.addEvent(
                            room = currentRoom,
                            title = titleInput,
                            rawJalaliDate = dateInput,
                            rawTimeRange = timeInput,
                            note = noteInput
                        )
                        if (created != null) {
                            events = store.events(currentRoom)
                            titleInput = ""
                            noteInput = ""
                            feedback = "رویداد «${created.title}» برای ${created.dateLongFa} ذخیره شد."
                                eventSheetOpen = false
                        } else {
                            feedback = "لطفاً عنوان را بنویسید و تاریخ شمسی معتبر وارد کنید (مثلاً ۱۴۰۵/۱۰/۰۵)."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RcalGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "ذخیره در تقویم ${currentRoom.titleFa}",
                        color = RcalBg,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(onClick = { eventSheetOpen = false }, modifier = Modifier.fillMaxWidth()) {
                    Text("انصراف", color = RcalSoftText)
                }
            }
        }
    }
    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف رویداد") },
            text = { Text("«${item.title}» از همین اتاق حذف شود؟ داده اتاق دیگر دست نمی‌خورد.") },
            confirmButton = {
                Button(
                    onClick = {
                        store.deleteEvent(currentRoom, item.id)
                        events = store.events(currentRoom)
                        feedback = "رویداد حذف شد."
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE57373))
                ) { Text("حذف", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("انصراف") }
            }
        )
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
                    colors = ButtonDefaults.buttonColors(containerColor = RcalGold)
                ) {
                    Text("متوجه شدم", color = RcalBg)
                }
            }
        )
    }
}


@Composable
private fun ReminderColorDot(item: RoomReminder) {
    Box(
        Modifier.size(12.dp).clip(CircleShape)
            .background(Color(RoomReminderOps.reminderColorHex(item)))
    )
}

@Composable
private fun ExpandableCalendarMenu(
    title: String,
    subtitle: String,
    open: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = RcalCard),
        border = BorderStroke(1.dp, RcalGold.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable { onToggle() }
                    .semantics { contentDescription = title; role = Role.Button; selected = open },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = RcalGold)
                    Text(subtitle, fontSize = 12.sp, color = RcalSoftText)
                }
                Text(if (open) "⌃" else "⌄", fontSize = 24.sp, color = RcalGold)
            }
            AnimatedVisibility(visible = open) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { content() }
            }
        }
    }
}

@Composable
private fun CalendarOrbitMark(modifier: Modifier = Modifier) {
    Canvas(modifier.semantics { contentDescription = "تصویر مداری تقویم بایوس" }) {
        val w = size.width
        val h = size.height
        drawCircle(Color(0xFF70E2CC).copy(alpha = 0.30f), radius = h * 0.46f,
            center = center, style = Stroke(width = 2f))
        drawRoundRect(
            color = Color(0xFF342D60),
            topLeft = Offset(w * 0.28f, h * 0.18f),
            size = androidx.compose.ui.geometry.Size(w * 0.44f, h * 0.64f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f)
        )
        drawRoundRect(
            color = Color(0xFF70E2CC),
            topLeft = Offset(w * 0.28f, h * 0.18f),
            size = androidx.compose.ui.geometry.Size(w * 0.44f, h * 0.64f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f),
            style = Stroke(width = 3f)
        )
        drawLine(Color(0xFFFFD580), Offset(w * 0.28f, h * 0.36f),
            Offset(w * 0.72f, h * 0.36f), strokeWidth = 4f)
        drawCircle(Color(0xFFD9F875), radius = h * 0.13f, center = Offset(w * 0.50f, h * 0.60f))
        drawCircle(Color(0xFFFFD580), radius = 5f, center = Offset(w * 0.84f, h * 0.24f))
        drawCircle(Color(0xFF70E2CC), radius = 4f, center = Offset(w * 0.16f, h * 0.76f))
    }
}

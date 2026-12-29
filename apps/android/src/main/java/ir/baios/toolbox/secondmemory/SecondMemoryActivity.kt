package ir.baios.toolbox.secondmemory

import ir.baios.toolbox.ui.AuroraPalette

import ir.baios.toolbox.nava.GlassScreen

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.AppRoomOps
import ir.baios.toolbox.rooms.LocalRoomStateStore
import ir.baios.toolbox.rooms.ROOM_BUSINESS_ENTRY_MESSAGE
import ir.baios.toolbox.rooms.ROOM_DONT_SHOW_AGAIN_LABEL
import ir.baios.toolbox.rooms.RoomState

private val SmBg = AuroraPalette.Ink
private val SmCard = AuroraPalette.ReadingPanel
private val SmDeep = AuroraPalette.Inset
private val SmGold = AuroraPalette.Lime
private val SmSoftText = AuroraPalette.Text

/**
 * Room-isolated second memory («حافظه دوم») screen.
 * Each space («زندگی هوشمند» / «کسب‌وکار هوشمند») shows strictly its own notes,
 * dated in Solar Hijri (شمسی). Business notes stay hidden until activation.
 */
class SecondMemoryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val requestedRoom = intent?.getStringExtra(EXTRA_ROOM_ID)?.let { AppRoom.fromId(it) }
        setContent {
            GlassScreen {
                SecondMemoryScreen(
                    context = this,
                    requestedRoom = requestedRoom,
                    onBack = { finish() }
                )
            }
        }
    }

    companion object {
        const val EXTRA_ROOM_ID = "ir.baios.toolbox.extra.SECOND_MEMORY_ROOM_ID"
    }
}

@Composable
private fun SecondMemoryScreen(
    context: android.content.Context,
    requestedRoom: AppRoom?,
    onBack: () -> Unit
) {
    val store = remember { SecondMemoryStore.fromContext(context) }
    val todayJalali = remember { SecondMemoryOps.todayJalali() }
    var roomState by remember { mutableStateOf(LocalRoomStateStore.load(context)) }
    var currentRoom by remember {
        mutableStateOf(SecondMemoryOps.resolveVisibleRoom(roomState, requestedRoom))
    }
    var query by remember { mutableStateOf("") }
    var notes by remember(currentRoom) { mutableStateOf(store.notes(currentRoom)) }

    var textInput by remember { mutableStateOf("") }
    var tagsInput by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }
    var editingId by remember { mutableStateOf<String?>(null) }

    var showBusinessNotice by remember { mutableStateOf(false) }
    var dontShowAgain by remember { mutableStateOf(false) }

    fun saveState(next: RoomState) {
        roomState = next
        LocalRoomStateStore.save(context, next)
    }

    fun refresh() {
        notes = store.search(currentRoom, query)
    }

    fun switchRoom(target: AppRoom) {
        if (target == AppRoom.BUSINESS && !roomState.businessActivated) return
        val (nextState, shouldShowNotice) = AppRoomOps.switchTo(roomState, target)
        saveState(nextState)
        currentRoom = target
        query = ""
        notes = store.notes(target)
        feedback = null
        editingId = null
        textInput = ""
        tagsInput = ""
        if (shouldShowNotice) {
            dontShowAgain = false
            showBusinessNotice = true
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = SmGold,
        unfocusedBorderColor = SmSoftText.copy(alpha = 0.6f),
        focusedLabelColor = SmGold,
        unfocusedLabelColor = SmSoftText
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
                        "حافظه دوم ${currentRoom.titleFa}",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = SmGold
                    )
                    Text(
                        "امروز: ${todayJalali.formatLongFa()} (${todayJalali.formatNumericFa()})",
                        fontSize = 12.sp,
                        color = SmSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = SmGold, fontSize = 15.sp)
                }
            }

            if (roomState.businessActivated) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SmDeep)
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
                                .background(if (selected) SmGold else Color.Transparent)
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
                                color = if (selected) SmBg else Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SmGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, SmGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نکته‌های «${currentRoom.titleFa}» فقط همین‌جا دیده می‌شوند و تاریخ هر نکته شمسی است.",
                    color = SmGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SmDeep,
                    border = BorderStroke(1.dp, SmGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SmCard),
                border = BorderStroke(1.dp, SmGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (editingId == null) "نکته تازه برای «${currentRoom.titleFa}»" else "ویرایش نکته «${currentRoom.titleFa}»",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SmGold
                    )
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        label = { Text("متن نکته") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tagsInput,
                        onValueChange = { tagsInput = it },
                        label = { Text("برچسب‌ها با ویرگول (اختیاری)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val editing = editingId
                            if (editing != null) {
                                if (store.editNote(currentRoom, editing, textInput, tagsInput)) {
                                    query = ""
                                    refresh()
                                    textInput = ""
                                    tagsInput = ""
                                    editingId = null
                                    feedback = "نکته در حافظه دوم «${currentRoom.titleFa}» ویرایش شد."
                                } else {
                                    feedback = "لطفاً متن نکته را بنویسید."
                                }
                            } else {
                                val created = store.addNote(currentRoom, textInput, tagsInput)
                                if (created != null) {
                                    query = ""
                                    refresh()
                                    textInput = ""
                                    tagsInput = ""
                                    feedback = "نکته در حافظه دوم «${created.roomLabel}» با تاریخ ${created.dateLongFa} ذخیره شد."
                                } else {
                                    feedback = if (textInput.isBlank()) {
                                        "لطفاً متن نکته را بنویسید."
                                    } else {
                                        "حافظه دوم این بخش پر است؛ سقف آن ۲۰۰ نکته است."
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SmGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (editingId == null) "ذخیره در حافظه دوم ${currentRoom.titleFa}" else "ثبت ویرایش",
                            color = SmBg,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (editingId != null) {
                        OutlinedButton(
                            onClick = {
                                editingId = null
                                textInput = ""
                                tagsInput = ""
                            },
                            border = BorderStroke(1.dp, SmGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("لغو ویرایش", color = SmGold, fontSize = 12.sp)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    notes = store.search(currentRoom, it)
                },
                label = { Text("جست‌وجو در نکته‌های همین بخش") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            if (notes.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SmCard,
                    border = BorderStroke(1.dp, SmGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (query.isBlank()) {
                            "هنوز نکته‌ای در حافظه دوم «${currentRoom.titleFa}» ثبت نشده است."
                        } else {
                            "در «${currentRoom.titleFa}» نکته‌ای با این جست‌وجو پیدا نشد."
                        },
                        color = SmSoftText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                notes.forEach { item ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = SmCard),
                        border = BorderStroke(1.dp, SmGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    item.text,
                                    fontSize = 15.sp,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SmGold.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        item.roomLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SmGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                "تاریخ شمسی: ${item.dateLongFa} (${item.dateNumericFa})",
                                fontSize = 12.sp,
                                color = SmSoftText
                            )
                            if (item.tags.isNotEmpty()) {
                                Text(
                                    item.tags.joinToString("  ") { "#$it" },
                                    fontSize = 12.sp,
                                    color = Color(0xFFFFDF8A)
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    editingId = item.id
                                    textInput = item.text
                                    tagsInput = item.tags.joinToString("، ")
                                    feedback = "متن نکته برای ویرایش در بالای صفحه آماده شد."
                                },
                                border = BorderStroke(1.dp, SmGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("ویرایش", color = SmGold, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    store.deleteNote(currentRoom, item.id)
                                    refresh()
                                    feedback = "نکته از حافظه دوم «${currentRoom.titleFa}» حذف شد."
                                },
                                border = BorderStroke(1.dp, Color(0xFFE57373)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("حذف از ${currentRoom.titleFa}", color = Color(0xFFFFB4B4), fontSize = 12.sp)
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
                    colors = ButtonDefaults.buttonColors(containerColor = SmGold)
                ) {
                    Text("متوجه شدم", color = SmBg)
                }
            }
        )
    }
}

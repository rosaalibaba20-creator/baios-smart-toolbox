package ir.baios.toolbox.notifications

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.reminders.ReminderAlarmScheduler
import ir.baios.toolbox.reminders.RoomReminderStore
import ir.baios.toolbox.reminders.RoomRemindersActivity
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.LocalRoomStateStore

/**
 * Local notification center built strictly from real on-phone reminders.
 * Each reminder notification can be toggled on/off separately per room.
 * No SMS, call, payment, shop connection, or server push.
 */
class NotificationCenterActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val roomState = LocalRoomStateStore.load(this)
        val initialRoom = AppRoom.fromId(intent.getStringExtra(EXTRA_ROOM_ID) ?: roomState.activeRoom.id)
            .let { if (it == AppRoom.BUSINESS && !roomState.businessActivated) AppRoom.LIFE else it }
        setContent {
            GlassScreen {
                NotificationCenterScreen(
                    initialRoom = initialRoom,
                    businessActivated = roomState.businessActivated,
                    onBack = { finish() },
                    onOpenReminders = { room ->
                        startActivity(
                            Intent(this, RoomRemindersActivity::class.java)
                                .putExtra(RoomRemindersActivity.EXTRA_ROOM_ID, room.id)
                        )
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_ROOM_ID = "ir.baios.toolbox.extra.NOTIFICATIONS_ROOM_ID"
    }
}

@Composable
private fun NotificationCenterScreen(
    initialRoom: AppRoom,
    businessActivated: Boolean,
    onBack: () -> Unit,
    onOpenReminders: (AppRoom) -> Unit
) {
    val context = LocalContext.current
    val reminderStore = remember(context) { RoomReminderStore.fromContext(context) }
    val prefStore = remember(context) { NotificationPrefStore.fromContext(context) }

    var activeRoom by remember { mutableStateOf(initialRoom) }
    var prefs by remember(activeRoom) { mutableStateOf(prefStore.load(activeRoom)) }
    val reminders = remember(activeRoom, prefs) { reminderStore.reminders(activeRoom) }
    val items = remember(reminders, prefs, activeRoom) {
        NotificationCenterOps.buildItems(reminders, prefs, activeRoom)
    }
    var feedback by remember { mutableStateOf<String?>(null) }

    fun hasNotificationPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true

    var permissionGranted by remember { mutableStateOf(hasNotificationPermission()) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        feedback = if (granted) "اجازه نمایش اعلان‌های یادآوری فعال شد."
        else "اجازه اعلان داده نشد؛ یادآوری‌ها همچنان روی گوشی ذخیره می‌شوند."
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("اعلان‌ها", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                    Text(
                        "فقط از یادآوری‌های واقعی ثبت‌شده روی گوشی ساخته می‌شوند.",
                        fontSize = 13.sp,
                        color = Nava.OnSurfaceVariant
                    )
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
            }

            if (businessActivated) {
                Row(
                    Modifier.fillMaxWidth().navaGlass(20).padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(AppRoom.LIFE, AppRoom.BUSINESS).forEach { room ->
                        val selected = activeRoom == room
                        Row(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) Nava.PrimaryContainer
                                    else Nava.SurfaceContainer.copy(alpha = 0.45f)
                                )
                                .clickable {
                                    activeRoom = room
                                    feedback = null
                                }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                room.titleFa,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Nava.OnPrimaryContainer else Nava.OnSurface
                            )
                        }
                    }
                }
            }

            if (!permissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Column(
                    Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("اجازه اعلان گوشی فعال نیست", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                    Text(
                        "برای نمایش اعلان یادآوری‌ها در ساعت مقرر، فقط با تأیید خودت می‌توانی اجازه اعلان را فعال کنی.",
                        fontSize = 12.sp,
                        color = Nava.OnSurfaceVariant
                    )
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Nava.PrimaryContainer,
                            contentColor = Nava.OnPrimaryContainer
                        )
                    ) {
                        Text("فعال‌سازی اجازه اعلان", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Master switch for this room.
            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "تنظیم اعلان فضای ${activeRoom.titleFa}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Nava.Primary
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
                        .clickable(role = Role.Switch) {
                            val next = NotificationCenterOps.setMaster(prefs, !prefs.masterEnabled)
                            prefStore.save(next)
                            prefs = next
                            reminders.forEach { reminder ->
                                if (next.isEnabledFor(reminder.id) && !reminder.isDone) {
                                    ReminderAlarmScheduler.schedule(context, reminder)
                                } else {
                                    ReminderAlarmScheduler.cancel(context, reminder)
                                }
                            }
                            feedback = if (next.masterEnabled) {
                                "اعلان‌های یادآور در فضای ${activeRoom.titleFa} روشن شد."
                            } else {
                                "اعلان‌های یادآور در فضای ${activeRoom.titleFa} خاموش شد."
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("اعلان یادآورهای این فضا", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                        Text(
                            if (prefs.masterEnabled) "روشن — اعلان هر یادآور را پایین جداگانه تنظیم کن"
                            else "خاموش — هیچ اعلانی در این فضا نمایش داده نمی‌شود",
                            fontSize = 12.sp,
                            color = Nava.OnSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.masterEnabled,
                        onCheckedChange = { enabled ->
                            val next = NotificationCenterOps.setMaster(prefs, enabled)
                            prefStore.save(next)
                            prefs = next
                            reminders.forEach { reminder ->
                                if (next.isEnabledFor(reminder.id) && !reminder.isDone) {
                                    ReminderAlarmScheduler.schedule(context, reminder)
                                } else {
                                    ReminderAlarmScheduler.cancel(context, reminder)
                                }
                            }
                            feedback = if (enabled) {
                                "اعلان‌های یادآور در فضای ${activeRoom.titleFa} روشن شد."
                            } else {
                                "اعلان‌های یادآور در فضای ${activeRoom.titleFa} خاموش شد."
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Nava.OnPrimaryContainer,
                            checkedTrackColor = Nava.PrimaryContainer
                        )
                    )
                }
            }

            // Real reminders list.
            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "اعلان یادآورهای واقعی (${items.size})",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.Primary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { onOpenReminders(activeRoom) }) {
                        Text("یادآورها", color = Nava.Primary)
                    }
                }

                if (items.isEmpty()) {
                    Text(
                        "هنوز هیچ یادآوری واقعی در فضای ${activeRoom.titleFa} ثبت نشده است. هیچ اعلان ساختگی یا نمایشی اینجا اضافه نمی‌شود.",
                        fontSize = 13.sp,
                        color = Nava.OnSurfaceVariant
                    )
                } else {
                    items.forEach { item ->
                        val rem = item.reminder
                        val toggle: (Boolean) -> Unit = { enabled ->
                            val next = NotificationCenterOps.setReminderEnabled(prefs, rem.id, enabled)
                            prefStore.save(next)
                            prefs = next
                            if (next.isEnabledFor(rem.id) && !rem.isDone) {
                                ReminderAlarmScheduler.schedule(context, rem)
                            } else {
                                ReminderAlarmScheduler.cancel(context, rem)
                            }
                            feedback = if (enabled) "اعلان «${rem.title}» روشن شد."
                            else "اعلان «${rem.title}» خاموش شد."
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
                                .clickable(enabled = !rem.isDone, role = Role.Switch) {
                                    toggle(!item.individuallyEnabled)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    rem.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (rem.isDone) Nava.OnSurfaceVariant else Nava.OnSurface
                                )
                                Text(
                                    buildString {
                                        append("${rem.dateNumericFa} — ساعت ${rem.timeLabel}")
                                        append(" • ${rem.repeatLabelFa}")
                                        if (rem.isDone) append(" • انجام شده")
                                        else if (!prefs.masterEnabled) append(" • فضای خاموش")
                                    },
                                    fontSize = 12.sp,
                                    color = Nava.OnSurfaceVariant
                                )
                            }
                            Switch(
                                checked = item.individuallyEnabled,
                                enabled = !rem.isDone,
                                onCheckedChange = toggle,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Nava.OnPrimaryContainer,
                                    checkedTrackColor = Nava.PrimaryContainer
                                )
                            )
                        }
                    }
                }
            }

            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("شفافیت اعلان‌ها", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                Text(
                    "محلی روی گوشی — هیچ پیام، تماس، تبلیغ، پرداخت، اتصال به مغازه یا اعلان از سرور وجود ندارد. اعلان‌های شخصی و کسب‌وکار کاملاً جدا نگهداری می‌شوند.",
                    fontSize = 12.sp,
                    color = Nava.OnSurfaceVariant
                )
            }

            if (feedback != null) {
                Text(
                    feedback.orEmpty(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Nava.PrimaryContainer,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

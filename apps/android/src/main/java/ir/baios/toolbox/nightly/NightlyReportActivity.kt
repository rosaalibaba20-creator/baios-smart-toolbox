package ir.baios.toolbox.nightly

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.reminders.RoomRemindersActivity
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.LocalRoomStateStore
import ir.baios.toolbox.today.PlanMyDayActivity

/**
 * Local «گزارش شبانه» screen built strictly from real on-device tasks, reminders, and responses.
 * Shows honest empty states when no real data exists.
 * Zero fake data, SMS, calls, payments, shop connections, or server uploads.
 */
class NightlyReportActivity : ComponentActivity() {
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
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    NightlyReportScreen(
                        initialRoom = initialRoom,
                        businessActivated = roomState.businessActivated,
                        onBack = { finish() },
                        onOpenReminders = { room ->
                            startActivity(
                                Intent(this, RoomRemindersActivity::class.java)
                                    .putExtra(RoomRemindersActivity.EXTRA_ROOM_ID, room.id)
                            )
                        },
                        onOpenPlanDay = {
                            startActivity(Intent(this, PlanMyDayActivity::class.java))
                        }
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_ROOM_ID = "ir.baios.toolbox.extra.NIGHTLY_ROOM_ID"
    }
}

@Composable
private fun NightlyReportScreen(
    initialRoom: AppRoom,
    businessActivated: Boolean,
    onBack: () -> Unit,
    onOpenReminders: (AppRoom) -> Unit,
    onOpenPlanDay: () -> Unit
) {
    val context = LocalContext.current
    var activeRoom by remember { mutableStateOf(initialRoom) }
    val snapshot = remember(activeRoom) {
        LocalNightlyReportStore.loadSnapshot(context, activeRoom)
    }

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
                Text("گزارش شبانه", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                Text(
                    "${snapshot.today.formatLongFa()} — فقط از داده‌های واقعی روی گوشی",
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
                            .clickable { activeRoom = room }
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

        // 1. جمع‌بندی امروز
        Column(
            Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("جمع‌بندی امروز", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
            if (snapshot.isCompletelyEmpty) {
                Text(
                    "امروز در فضای ${activeRoom.titleFa} هنوز هیچ کار، یادآوری یا پاسخ واقعی ثبت نشده است. این گزارش هیچ داده ساختگی نشان نمی‌دهد.",
                    fontSize = 13.sp,
                    color = Nava.OnSurfaceVariant
                )
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "انجام‌شده: ${NightlyReportBuilder.countFa(snapshot.completedCount)}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.PrimaryContainer
                    )
                    Text(
                        "مانده: ${NightlyReportBuilder.countFa(snapshot.remainingCount)}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.Primary
                    )
                    Text(
                        "فردا: ${NightlyReportBuilder.countFa(snapshot.tomorrowCount)}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.OnSurface
                    )
                }
                if (snapshot.todayResponsesTotal > 0) {
                    Text(
                        "پاسخ‌های ثبت‌شده امروز: ${NightlyReportBuilder.countFa(snapshot.todayResponsesTotal)} " +
                            "(قبول: ${NightlyReportBuilder.countFa(snapshot.todayResponsesAccepted)} • " +
                            "بعداً: ${NightlyReportBuilder.countFa(snapshot.todayResponsesLater)} • " +
                            "رد: ${NightlyReportBuilder.countFa(snapshot.todayResponsesRejected)})",
                        fontSize = 12.sp,
                        color = Nava.OnSurfaceVariant
                    )
                }
            }
        }

        // 2. کارهای انجام‌شده
        Column(
            Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "کارهای انجام‌شده (${NightlyReportBuilder.countFa(snapshot.completedTodayReminders.size)})",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Nava.PrimaryContainer
            )
            if (snapshot.completedTodayReminders.isEmpty()) {
                Text(
                    "مورد انجام‌شده واقعی برای امروز ثبت نشده است.",
                    fontSize = 13.sp,
                    color = Nava.OnSurfaceVariant
                )
            } else {
                snapshot.completedTodayReminders.forEach { rem ->
                    ReportLineCard(
                        title = rem.title,
                        subtitle = "ساعت ${rem.timeLabel} • انجام‌شده"
                    )
                }
            }
        }

        // 3. کارهای مانده
        Column(
            Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "کارهای مانده (${NightlyReportBuilder.countFa(snapshot.remainingCount)})",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Nava.Primary
            )
            if (snapshot.remainingCount == 0) {
                Text(
                    "هیچ کار یا یادآوری مانده واقعی در فضای ${activeRoom.titleFa} وجود ندارد.",
                    fontSize = 13.sp,
                    color = Nava.OnSurfaceVariant
                )
            } else {
                snapshot.overdueReminders.forEach { rem ->
                    ReportLineCard(
                        title = rem.title,
                        subtitle = "گذشته (${rem.dateNumericFa}) • ساعت ${rem.timeLabel}"
                    )
                }
                snapshot.remainingTodayReminders.forEach { rem ->
                    ReportLineCard(
                        title = rem.title,
                        subtitle = "امروز • ساعت ${rem.timeLabel}"
                    )
                }
                snapshot.personalTasks.forEach { task ->
                    ReportLineCard(
                        title = task,
                        subtitle = "کار ثبت‌شده صوتی (شخصی)"
                    )
                }
            }
        }

        // 4. برنامه فردا
        Column(
            Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "برنامه فردا (${snapshot.tomorrow.formatNumericFa()})",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Nava.Primary
            )
            if (snapshot.tomorrowReminders.isEmpty()) {
                Text(
                    "برای فردا هنوز یادآوری واقعی در فضای ${activeRoom.titleFa} ثبت نشده است.",
                    fontSize = 13.sp,
                    color = Nava.OnSurfaceVariant
                )
            } else {
                snapshot.tomorrowReminders.forEach { rem ->
                    ReportLineCard(
                        title = rem.title,
                        subtitle = "فردا • ساعت ${rem.timeLabel} • ${rem.repeatLabelFa}"
                    )
                }
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { onOpenReminders(activeRoom) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Nava.PrimaryContainer,
                    contentColor = Nava.OnPrimaryContainer
                )
            ) {
                Text("یادآورها", fontWeight = FontWeight.Bold)
            }
            if (activeRoom == AppRoom.LIFE) {
                Button(
                    onClick = onOpenPlanDay,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Nava.SurfaceHigh,
                        contentColor = Nava.OnSurface
                    )
                ) {
                    Text("امروزم را بچین", fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(
            Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("شفافیت و حریم خصوصی", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
            Text(
                "محلی روی گوشی — هیچ داده ساختگی، پیام، تماس، پرداخت، اتصال به مغازه یا ارسال به سرور وجود ندارد. داده‌های شخصی و کسب‌وکار کاملاً جدا نگهداری می‌شوند.",
                fontSize = 12.sp,
                color = Nava.OnSurfaceVariant
            )
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ReportLineCard(title: String, subtitle: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
        Text(subtitle, fontSize = 12.sp, color = Nava.OnSurfaceVariant)
    }
}

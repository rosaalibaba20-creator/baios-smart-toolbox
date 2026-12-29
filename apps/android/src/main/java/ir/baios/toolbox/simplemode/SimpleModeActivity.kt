package ir.baios.toolbox.simplemode

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.finance.FinanceBoxActivity
import ir.baios.toolbox.morning.MorningReportActivity
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.nightly.NightlyReportActivity
import ir.baios.toolbox.reminders.RoomRemindersActivity
import ir.baios.toolbox.roomcalendar.RoomCalendarActivity
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.secondmemory.SecondMemoryActivity
import ir.baios.toolbox.today.PlanMyDayActivity
import ir.baios.toolbox.voice.VoiceActivity

/**
 * حالت ساده و کم‌حواس‌پرتی (کاملاً محلی روی گوشی):
 * صفحه‌ای خلوت با دکمه‌های بزرگ برای کارهای اصلی روز.
 * هیچ قابلیتی از برنامه حذف نمی‌شود و انتخاب‌ها فقط روی همین گوشی ذخیره می‌شوند.
 */
class SimpleModeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                var settings by remember { mutableStateOf(SimpleModeStore.load(this)) }
                SimpleModeScreen(
                    settings = settings,
                    onUpdate = { next ->
                        settings = next
                        SimpleModeStore.save(this, next)
                    },
                    onOpenAction = { action -> openAction(action) },
                    onBack = { finish() }
                )
            }
        }
    }

    private fun openAction(action: SimpleActionId) {
        val intent = when (action) {
            SimpleActionId.VOICE -> Intent(this, VoiceActivity::class.java)
            SimpleActionId.PLAN_DAY -> Intent(this, PlanMyDayActivity::class.java)
            SimpleActionId.REMINDERS -> Intent(this, RoomRemindersActivity::class.java)
                .putExtra(RoomRemindersActivity.EXTRA_ROOM_ID, AppRoom.LIFE.id)
            SimpleActionId.CALENDAR -> Intent(this, RoomCalendarActivity::class.java)
                .putExtra(RoomCalendarActivity.EXTRA_ROOM_ID, AppRoom.LIFE.id)
            SimpleActionId.SECOND_MEMORY -> Intent(this, SecondMemoryActivity::class.java)
                .putExtra(SecondMemoryActivity.EXTRA_ROOM_ID, AppRoom.LIFE.id)
            SimpleActionId.MORNING -> Intent(this, MorningReportActivity::class.java)
            SimpleActionId.NIGHTLY -> Intent(this, NightlyReportActivity::class.java)
            SimpleActionId.FINANCE -> Intent(this, FinanceBoxActivity::class.java)
        }
        startActivity(intent)
    }
}

@Composable
private fun SimpleModeScreen(
    settings: SimpleModeSettings,
    onUpdate: (SimpleModeSettings) -> Unit,
    onOpenAction: (SimpleActionId) -> Unit,
    onBack: () -> Unit
) {
    var showCustomize by rememberSaveable { mutableStateOf(false) }
    val actions = SimpleModeOps.visibleActions(settings)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "حالت ساده و کم‌حواس‌پرتی",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.OnSurface
                    )
                    Text(
                        "دکمه‌های بزرگ برای کارهای اصلی روز",
                        fontSize = 13.sp,
                        color = Nava.OnSurfaceVariant
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = Nava.Primary)
                }
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .navaGlass(24)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                actions.forEach { action ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = settings.buttonMinHeightDp.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Nava.SurfaceContainer.copy(alpha = 0.72f))
                            .clickable { onOpenAction(action) }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("simple-action-${action.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(action.emoji, fontSize = if (settings.largeButtons) 28.sp else 22.sp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                action.titleFa,
                                fontSize = if (settings.largeButtons) 18.sp else 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Nava.OnSurface
                            )
                            if (settings.showBriefHints) {
                                Text(
                                    action.subtitleFa,
                                    fontSize = 12.sp,
                                    color = Nava.OnSurfaceVariant
                                )
                            }
                        }
                        Text("←", fontSize = 18.sp, color = Nava.PrimaryContainer)
                    }
                }
            }

            OutlinedButton(
                onClick = { showCustomize = !showCustomize },
                border = BorderStroke(1.dp, Nava.GlassBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (showCustomize) "بستن تنظیم دکمه‌ها" else "انتخاب دکمه‌های این صفحه",
                    color = Nava.OnSurface,
                    fontSize = 14.sp
                )
            }

            if (showCustomize) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .navaGlass(22)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "انتخاب‌های شخصی‌سازی (فقط روی گوشی)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.Primary
                    )
                    Text(
                        "خاموش کردن یک دکمه فقط آن را از این صفحه خلوت پنهان می‌کند و هیچ قابلیتی از برنامه حذف نمی‌شود.",
                        fontSize = 12.sp,
                        color = Nava.OnSurfaceVariant,
                        lineHeight = 19.sp
                    )
                    ToggleRow(
                        title = "دکمه‌های خیلی بزرگ",
                        checked = settings.largeButtons,
                        onChange = { onUpdate(settings.copy(largeButtons = it)) }
                    )
                    ToggleRow(
                        title = "نمایش توضیح کوتاه زیر هر دکمه",
                        checked = settings.showBriefHints,
                        onChange = { onUpdate(settings.copy(showBriefHints = it)) }
                    )
                    SimpleActionId.entries.forEach { action ->
                        val isEnabled = action.id in settings.enabledIds
                        ToggleRow(
                            title = "${action.emoji} ${action.titleFa}",
                            checked = isEnabled,
                            onChange = { onUpdate(SimpleModeOps.toggleAction(settings, action.id)) }
                        )
                    }
                    TextButton(
                        onClick = { onUpdate(SimpleModeOps.resetDefaults()) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("بازگردانی به حالت پیش‌فرض", color = Nava.Primary)
                    }
                }
            }

            Text(
                "همه انتخاب‌ها فقط روی همین گوشی ذخیره می‌شوند؛ هیچ پیام، تماس، پرداخت، اتصال به مغازه یا ارسال به سرور وجود ندارد.",
                fontSize = 12.sp,
                color = Nava.OnSurfaceVariant,
                lineHeight = 19.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            OutlinedButton(
                onClick = onBack,
                border = BorderStroke(1.dp, Nava.GlassBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("بازگشت به نمای کامل برنامه", color = Nava.OnSurface, fontSize = 15.sp)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            title,
            fontSize = 14.sp,
            color = Nava.OnSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Nava.OnPrimaryContainer,
                checkedTrackColor = Nava.PrimaryContainer,
                uncheckedThumbColor = Nava.OnSurface,
                uncheckedTrackColor = Nava.SurfaceHighest
            )
        )
    }
}

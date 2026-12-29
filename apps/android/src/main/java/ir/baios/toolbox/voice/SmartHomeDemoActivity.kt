package ir.baios.toolbox.voice

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.ui.AuroraPalette

private val DemoCard = AuroraPalette.ReadingPanel
private val DemoAccent = AuroraPalette.Lime
private val DemoText = AuroraPalette.Text
private val DemoMuted = AuroraPalette.Muted
private val DemoSoft = AuroraPalette.PaleLime
private val DemoWarn = Color(0xFFFFD180)

/**
 * Local-only demo screen for «خانه هوشمند (نمایشی)».
 * NEVER controls real hardware, locks, alarms, or heaters.
 * Every state change requires explicit touch confirmation.
 */
class SmartHomeDemoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                SmartHomeDemoScreen(onBack = { finish() })
            }
        }
    }
}

@Composable
private fun SmartHomeDemoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var devices by remember { mutableStateOf(LocalSmartHomeDemoStore.load(context)) }
    var pendingToggle by remember { mutableStateOf<Pair<SmartHomeDemoDevice, Boolean>?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "خانه هوشمند (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = DemoText
                    )
                    Text(
                        "فقط شبیه‌سازی محلی روی گوشی · بدون کنترل وسیله واقعی",
                        fontSize = 12.sp,
                        color = DemoMuted
                    )
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = DemoSoft) }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DemoCard),
                border = BorderStroke(1.dp, DemoWarn.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "نمایشی و محلی",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = DemoWarn
                    )
                    Text(
                        "هیچ وسیله واقعی، بلوتوث، وای‌فای یا سخت‌افزاری کنترل نمی‌شود. فرمان‌های حساس مثل قفل در، دزدگیر و بخاری همچنان در دسته قرمز مسدود هستند.",
                        fontSize = 12.sp,
                        color = DemoText,
                        lineHeight = 20.sp
                    )
                }
            }

            feedback?.let {
                Text(it, fontSize = 13.sp, color = DemoSoft)
            }

            devices.forEach { device ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = DemoCard),
                    border = BorderStroke(
                        1.dp,
                        if (device.isOn) DemoAccent.copy(alpha = 0.65f) else AuroraPalette.Rim
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    device.titleFa,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DemoText
                                )
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = DemoWarn.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        "نمایشی",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DemoWarn,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                "${device.roomLabelFa} · وضعیت: ${if (device.isOn) "روشن (نمایشی)" else "خاموش (نمایشی)"}",
                                fontSize = 12.sp,
                                color = DemoMuted
                            )
                        }
                        Button(
                            onClick = { pendingToggle = device to !device.isOn },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (device.isOn) AuroraPalette.Inset else DemoAccent,
                                contentColor = if (device.isOn) DemoText else AuroraPalette.OnLime
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (device.isOn) "خاموش" else "روشن", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    pendingToggle?.let { (device, targetOn) ->
        AlertDialog(
            onDismissRequest = { pendingToggle = null },
            title = { Text("تأیید لمسی (نمایشی)") },
            text = {
                Text(
                    "آیا حالت نمایشی «${device.titleFa}» روی همین گوشی به «${if (targetOn) "روشن" else "خاموش"}» تغییر کند؟ هیچ وسیله واقعی کنترل نمی‌شود."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val (updated, _) = SmartHomeDemoOps.toggle(devices, device.id, targetOn)
                    devices = updated
                    LocalSmartHomeDemoStore.save(context, updated)
                    feedback = "وضعیت نمایشی «${device.titleFa}» فقط روی گوشی ${if (targetOn) "روشن" else "خاموش"} شد."
                    pendingToggle = null
                }) { Text("تأیید") }
            },
            dismissButton = {
                TextButton(onClick = { pendingToggle = null }) { Text("انصراف") }
            }
        )
    }
}

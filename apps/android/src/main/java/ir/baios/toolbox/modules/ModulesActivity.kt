package ir.baios.toolbox.modules

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DeepGreen = Color(0xFF0B3D2E)
private val PanelGreen = Color(0xFF114C3A)
private val Gold = Color(0xFFC9A227)
private val Pearl = Color(0xFFF5EFE0)
private val Muted = Color(0xFFB9C4BC)

/** «انتخاب بخش‌ها» — the modular choice page with the trust ledger.
 *  Every section starts off, each one switches separately, choices stay
 *  on this phone, and demo offers appear only for sections the user
 *  switched on, always with a clear «نمایشی» label. */
class ModulesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    ModulesScreen(onBack = { finish() })
                }
            }
        }
    }

    @Composable
    private fun ModulesScreen(onBack: () -> Unit) {
        var enabled by remember { mutableStateOf(ModuleStore.enabled(this)) }
        var ledger by remember { mutableStateOf(ModuleStore.ledger(this)) }
        var confirmClear by remember { mutableStateOf(false) }
        val dateFormat = remember {
            SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US)
        }

        Column(
            Modifier
                .fillMaxSize()
                .background(DeepGreen)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "🧩 انتخاب بخش‌ها",
                    color = Pearl,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(onClick = onBack) {
                    Text("بازگشت", color = Gold)
                }
            }
            Text(
                "خودت انتخاب می‌کنی کدام بخش فعال باشد. هیچ بخشی از پیش روشن نیست " +
                    "و پیام فقط از بخشی می‌آید که خودت روشن کرده‌ای. " +
                    "انتخاب‌ها فقط روی همین گوشی می‌مانند.",
                color = Muted,
                fontSize = 15.sp,
            )

            for (module in ModuleCatalog.modules) {
                val on = module.id in enabled
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(PanelGreen, RoundedCornerShape(16.dp))
                        .border(
                            1.dp,
                            if (on) Gold else Color.Transparent,
                            RoundedCornerShape(16.dp),
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            module.title,
                            color = Pearl,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(module.description, color = Muted, fontSize = 14.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (on) "روشن است؛ پیام این بخش می‌تواند بیاید."
                            else "خاموش است؛ هیچ پیامی از این بخش نمی‌آید.",
                            color = if (on) Gold else Muted,
                            fontSize = 13.sp,
                        )
                    }
                    Switch(
                        checked = on,
                        onCheckedChange = { checked ->
                            enabled = ModuleStore.setEnabled(this@ModulesActivity, module.id, checked)
                            ledger = ModuleStore.ledger(this@ModulesActivity)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DeepGreen,
                            checkedTrackColor = Gold,
                        ),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                "پیشنهادهای نمایشی بخش‌های فعال",
                color = Pearl,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
            )
            val offers = ModuleSelection.demoOffers(enabled)
            if (offers.isEmpty()) {
                Text(
                    "هنوز هیچ بخشی را روشن نکرده‌ای، پس هیچ پیشنهادی هم دیده نمی‌شود. " +
                        "هر بخشی را که روشن کنی، نمونه نمایشی همان بخش این‌جا می‌آید.",
                    color = Muted,
                    fontSize = 15.sp,
                )
            } else {
                for (offer in offers) {
                    Text(
                        "• $offer",
                        color = Pearl,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PanelGreen, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                    )
                }
                Text(
                    "این‌ها فقط نمونه نمایشی‌اند و پیشنهاد واقعی نیستند.",
                    color = Gold,
                    fontSize = 13.sp,
                )
            }

            Spacer(Modifier.height(4.dp))
            Text(
                "📒 دفتر اعتماد",
                color = Pearl,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "هر بار که بخشی را روشن یا خاموش کنی، این‌جا با تاریخ و ساعت ثبت می‌شود " +
                    "تا همیشه بدانی چه اجازه‌ای داده‌ای.",
                color = Muted,
                fontSize = 14.sp,
            )
            if (ledger.isEmpty()) {
                Text("دفتر اعتماد هنوز خالی است.", color = Muted, fontSize = 15.sp)
            } else {
                for (entry in ledger) {
                    Text(
                        "• " + entry.label(dateFormat.format(Date(entry.atMillis))),
                        color = Pearl,
                        fontSize = 14.sp,
                    )
                }
                if (confirmClear) {
                    Button(
                        onClick = {
                            ModuleStore.clearLedger(this@ModulesActivity)
                            ledger = emptyList()
                            confirmClear = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Gold),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("مطمئنم؛ دفتر اعتماد پاک شود", color = DeepGreen)
                    }
                    OutlinedButton(
                        onClick = { confirmClear = false },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("نه، نگهش دار", color = Gold)
                    }
                } else {
                    OutlinedButton(
                        onClick = { confirmClear = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("پاک کردن دفتر اعتماد", color = Gold)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

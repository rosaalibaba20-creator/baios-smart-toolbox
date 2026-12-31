package ir.baios.toolbox.dwp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.navaGlass

/**
 * «کارمندان دیجیتال من» در حالت آزمایشگاهی قرارداد DWP نسخه ۱.
 * داده ساختگی است؛ استخدام و اجرای واقعی فعال نیست.
 * گرافیک، رنگ و آیکون‌های تصویب‌شده تغییر نکرده‌اند.
 */
class DigitalEmployeesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent { GlassScreen { DigitalEmployeesScreen(onBack = { finish() }) } }
    }
}

@Composable
private fun DigitalEmployeesScreen(onBack: () -> Unit) {
    val client = remember { DwpMockClient() }
    var query by remember { mutableStateOf("بهای تولید شیرینی من را حساب کن") }
    var results by remember { mutableStateOf(client.employees()) }
    var showCost by remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(onClick = onBack) { Text("بازگشت", color = Color.White) }
            Text("کارمندان دیجیتال من", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(
                "حالت آزمایشگاهی • داده ساختگی • استخدام و اجرای واقعی فعال نیست",
                color = Color(0xFFFFD54F), fontSize = 14.sp
            )
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                label = { Text("چه کاری می‌خواهید انجام شود؟") },
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(onClick = { results = client.discover(query) }) {
                Text("پیدا کردن متخصص", color = Color.White)
            }
            if (results.isEmpty()) {
                Text("متخصص آماده‌ای برای این درخواست در نمونه آزمایشگاهی نیست.", color = Color.White)
            }
            results.forEach { employee ->
                Column(Modifier.fillMaxWidth().navaGlass().padding(14.dp)) {
                    Text(employee.nameFa, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(employee.titleFa, color = Color.White)
                    Text(employee.skillFa, color = Color(0xFFB9C6FF))
                    Text(
                        if (employee.ready) "آماده در نمونه آزمایشگاهی" else "در حال آماده‌سازی",
                        color = if (employee.ready) Color(0xFF69F0AE) else Color(0xFFFFD54F)
                    )
                    Text("نمونه درخواست: ${employee.sampleRequestFa}", color = Color.White)
                    if (employee.ready) {
                        TextButton(onClick = { showCost = true }) {
                            Text("مشاهده نتیجه نمونه هزینه", color = Color.White)
                        }
                    }
                }
            }
            if (showCost) {
                val cost = client.costReference()
                Column(Modifier.fillMaxWidth().navaGlass().padding(14.dp)) {
                    Text("نتیجه نمونه مأموریت", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("بهای تمام‌شده هر واحد: ${cost.unitCostToman} تومان", color = Color.White)
                    Text("هزینه کل: ${cost.totalCostToman} تومان", color = Color.White)
                    Text("سود هر واحد: ${cost.profitPerUnitToman} تومان", color = Color.White)
                    Text("حاشیه سود: ${cost.marginPercent} درصد", color = Color.White)
                    cost.assumptionsFa.forEach { Text(it, color = Color(0xFFFFD54F)) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "اتصال به Backend واقعی پس از تحویل قرارداد نهایی و مجوز مدیرعامل انجام می‌شود.",
                color = Color.White
            )
        }
    }
}

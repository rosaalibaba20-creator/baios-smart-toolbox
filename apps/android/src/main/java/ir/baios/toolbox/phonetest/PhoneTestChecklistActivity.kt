package ir.baios.toolbox.phonetest

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass

/** چک‌لیست محلی تست گوشی؛ هیچ گزارشی خودکار ارسال نمی‌شود. */
class PhoneTestChecklistActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent { GlassScreen { PhoneTestChecklistScreen(onBack = { finish() }) } }
    }
}

@Composable
private fun PhoneTestChecklistScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var states by remember { mutableStateOf(PhoneTestChecklistModel.load(context)) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull().orEmpty()
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("چک‌لیست تست گوشی", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                    Text("نسخه برنامه: ${versionName.ifBlank { "نامشخص" }}؛ نتیجه هر مورد فقط روی همین گوشی ذخیره می‌شود.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
            }
            PhoneTestChecklistModel.items.forEach { item ->
                Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(item.titleFa, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                    Text(item.hintFa, fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        PhoneTestState.entries.forEach { state ->
                            val selected = states[item.id] == state
                            TextButton(onClick = {
                                states = PhoneTestChecklistModel.setState(states, item.id, state)
                                PhoneTestChecklistModel.save(context, states)
                                feedback = "«${item.titleFa}» با حالت «${state.titleFa}» روی گوشی ذخیره شد."
                            }) {
                                Text((if (selected) "✓ " else "") + state.titleFa,
                                    color = if (selected) Nava.PrimaryContainer else Nava.Primary,
                                    fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("گزارش آماده کپی", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                Text(PhoneTestChecklistModel.report(versionName, states),
                    fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                TextButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText(
                        "گزارش تست گوشی بایوس",
                        PhoneTestChecklistModel.report(versionName, states)
                    ))
                    feedback = "گزارش کپی شد؛ ارسال آن فقط با انتخاب خودت انجام می‌شود."
                }) { Text("کپی گزارش", color = Nava.Primary, fontWeight = FontWeight.Bold) }
            }
            feedback?.let { Text(it, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Nava.PrimaryContainer) }
            Spacer(Modifier.height(8.dp))
        }
    }
}

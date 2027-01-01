package ir.baios.toolbox.accessibility

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass

/** دسترسی‌پذیری محلی؛ قالب، رنگ و آیکون‌های برنامه تغییر نمی‌کنند. */
class AccessibilityActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent { GlassScreen { AccessibilityScreen { finish() } } }
    }
}

@Composable
private fun AccessibilityScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(AccessibilityStore.load(context)) }
    var feedback by remember { mutableStateOf<String?>(null) }
    fun update(next: AccessibilitySettings, message: String) {
        settings = next
        AccessibilityStore.save(context, next)
        feedback = message
    }
    val baseDensity = LocalDensity.current
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(baseDensity.density, baseDensity.fontScale * settings.fontScale)
    ) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("دسترسی‌پذیری", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                    Text("خواناتر و لمس آسان‌تر؛ فقط روی همین گوشی و با همان قالب برنامه.",
                        fontSize = 13.sp, color = if (settings.highContrast) Nava.OnSurface else Nava.OnSurfaceVariant)
                }
                TextButton(onClick = onBack, modifier = Modifier.heightIn(min = settings.minTouchDp.dp)) {
                    Text("بازگشت", color = Nava.Primary)
                }
            }
            Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Toggle("متن بزرگ‌تر", "متن این بخش بزرگ‌تر می‌شود و انتخاب روی گوشی می‌ماند.",
                    settings.largeText, settings) {
                    update(settings.copy(largeText = it), "اندازه متن ذخیره شد.")
                }
                Toggle("کنتراست بیشتر", "نوشته‌ها و مرز دکمه‌ها پررنگ‌تر می‌شوند؛ رنگ و قالب برنامه عوض نمی‌شود.",
                    settings.highContrast, settings) {
                    update(settings.copy(highContrast = it), "کنتراست ذخیره شد.")
                }
                Toggle("دکمه‌های لمسی بزرگ‌تر", "هدف لمس دست‌کم ۵۶ واحد می‌شود تا زدن دکمه آسان‌تر باشد.",
                    settings.largeTouchTargets, settings) {
                    update(settings.copy(largeTouchTargets = it), "اندازه دکمه‌های لمسی ذخیره شد.")
                }
            }
            Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("راهنمای لمس", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                Text("• هر ردیف را می‌توانی لمس کنی؛ لازم نیست دقیقاً روی کلید بزنی.",
                    fontSize = 14.sp, color = if (settings.highContrast) Nava.OnSurface else Nava.OnSurfaceVariant)
                Text("• برای فرمان حساس، برنامه همیشه پیش‌نمایش و تأیید لمسی می‌خواهد.",
                    fontSize = 14.sp, color = if (settings.highContrast) Nava.OnSurface else Nava.OnSurfaceVariant)
                Text("• این انتخاب‌ها به سرور یا مغازه ارسال نمی‌شوند.",
                    fontSize = 14.sp, color = if (settings.highContrast) Nava.OnSurface else Nava.OnSurfaceVariant)
            }
            feedback?.let { Text(it, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Nava.PrimaryContainer) }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun Toggle(title: String, subtitle: String, checked: Boolean,
                   settings: AccessibilitySettings, onChange: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().heightIn(min = settings.minTouchDp.dp).clip(shape)
            .background(Nava.SurfaceContainer.copy(alpha = if (settings.highContrast) 0.9f else 0.55f))
            .then(if (settings.highContrast) Modifier.border(2.dp, Nava.OnSurface, shape) else Modifier)
            .clickable(role = Role.Switch) { onChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
            Text(subtitle, fontSize = 12.sp,
                color = if (settings.highContrast) Nava.OnSurface else Nava.OnSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Nava.OnPrimaryContainer,
                checkedTrackColor = Nava.PrimaryContainer))
    }
}

package ir.baios.toolbox.tinyasr

import android.content.Intent
import android.net.Uri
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
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.voice.VoiceActivity
import java.util.Locale

/** Optional TinyASR prerequisite: separate official model download,
 *  import into app-private storage, on-device recognition, fallback. */
class TinyAsrActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                TinyAsrScreen(
                    onBack = { finish() },
                    onTestVoice = {
                        startActivity(Intent(this, VoiceActivity::class.java))
                    }
                )
            }
        }
    }
}

@Composable
private fun TinyAsrScreen(onBack: () -> Unit, onTestVoice: () -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { TinyAsrStore(context) }
    var refresh by remember { mutableStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val installed = remember(refresh) { store.isInstalled() }
    val enabled = remember(refresh) { store.enabled }
    val status = remember(refresh) { store.statusFa() }

    val modelPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            feedback = "در حال بررسی مدل فارسی…"
            Thread {
                val result = store.import(uri, model = true)
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    feedback = result.fold(
                        onSuccess = { "مدل فارسی نصب شد (${formatMb(it)}). حالا فایل تشخیص سکوت را هم نصب کن." },
                        onFailure = { it.message ?: "مدل فارسی نصب نشد." }
                    )
                    refresh++
                }
            }.start()
        }
    }
    val vadPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            feedback = "در حال بررسی فایل تشخیص سکوت…"
            Thread {
                val result = store.import(uri, model = false)
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    feedback = result.fold(
                        onSuccess = { "فایل تشخیص سکوت نصب شد (${formatMb(it)})." },
                        onFailure = { it.message ?: "فایل تشخیص سکوت نصب نشد." }
                    )
                    refresh++
                }
            }.start()
        }
    }

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure { feedback = "مرورگر برای دانلود باز نشد." }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "تشخیص صدای فارسی TinyASR",
                        fontSize = 24.sp, fontWeight = FontWeight.Bold,
                        color = Nava.OnSurface
                    )
                    Text(
                        "پیش‌نیاز اختیاری برای شنیدن بهتر فرمان‌ها؛ صدا روی همین گوشی می‌ماند.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant
                    )
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
            }

            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("وضعیت", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                Text(status, fontSize = 14.sp, color = Nava.OnSurface)
                Text(
                    "مدل رسمی فارسی حدود ۳۶ مگابایت و جدا از برنامه دانلود می‌شود؛ " +
                        "فایل تشخیص سکوت حدود ۱٫۹ مگابایت است. اگر نصب نباشد یا خاموش باشد، " +
                        "تشخیص صدای فعلی گوشی خودکار استفاده می‌شود.",
                    fontSize = 13.sp, color = Nava.OnSurfaceVariant
                )
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
                        .clickable(role = Role.Switch, enabled = installed) {
                            store.enabled = !enabled
                            feedback = if (!enabled) "TinyASR روشن شد."
                            else "TinyASR خاموش شد؛ روش فعلی گوشی استفاده می‌شود."
                            refresh++
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "استفاده از TinyASR",
                            fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            color = Nava.OnSurface
                        )
                        Text(
                            if (installed) "با خاموش‌کردن، روش فعلی گوشی برمی‌گردد."
                            else "بعد از نصب هر دو فایل فعال می‌شود.",
                            fontSize = 12.sp, color = Nava.OnSurfaceVariant
                        )
                    }
                    Switch(
                        checked = enabled && installed,
                        onCheckedChange = {
                            if (installed) {
                                store.enabled = it
                                refresh++
                            }
                        },
                        enabled = installed,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Nava.OnPrimaryContainer,
                            checkedTrackColor = Nava.PrimaryContainer
                        )
                    )
                }
            }

            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "نصب در دو گام",
                    fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Nava.Primary
                )
                Text(
                    "۱) هر فایل را از منبع رسمی دانلود کن. ۲) به همین صفحه برگرد و همان فایل را انتخاب کن. " +
                        "برنامه فایل را بررسی می‌کند و فقط داخل حافظه خودش نگه می‌دارد.",
                    fontSize = 13.sp, color = Nava.OnSurfaceVariant
                )
                ActionRow("دانلود مدل رسمی فارسی", "fa.tzf.gz • حدود ۳۶ مگابایت") {
                    openUrl(TinyAsrModel.MODEL_DOWNLOAD_URL)
                }
                ActionRow("انتخاب مدل دانلودشده", "فایل fa.tzf.gz یا fa.tzf") {
                    modelPicker.launch(arrayOf("*/*"))
                }
                ActionRow("دانلود فایل تشخیص سکوت", "silero_vad.onnx.gz • حدود ۱٫۹ مگابایت") {
                    openUrl(TinyAsrModel.VAD_DOWNLOAD_URL)
                }
                ActionRow("انتخاب فایل تشخیص سکوت", "فایل silero_vad.onnx.gz یا silero_vad.onnx") {
                    vadPicker.launch(arrayOf("*/*"))
                }
                if (installed) {
                    ActionRow("تست با فرمان صوتی", "صفحه دستیار باز می‌شود؛ بگو «بایوس ساعت چنده»") {
                        onTestVoice()
                    }
                }
                ActionRow("حذف مدل از گوشی", "هر دو فایل و انتخاب روشن‌بودن پاک می‌شوند") {
                    store.deleteAll()
                    feedback = "مدل TinyASR از گوشی حذف شد؛ روش فعلی گوشی استفاده می‌شود."
                    refresh++
                }
            }

            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "حریم خصوصی و مجوز",
                    fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Nava.Primary
                )
                Text(
                    "• میکروفون فقط در جلسه فرمان صوتی روشن است و شنود پس‌زمینه نداریم.",
                    fontSize = 13.sp, color = Nava.OnSurfaceVariant
                )
                Text(
                    "• صدا و متن فرمان برای TinyASR به سرور یا مغازه ارسال نمی‌شود.",
                    fontSize = 13.sp, color = Nava.OnSurfaceVariant
                )
                Text(
                    "• ${TinyAsrModel.LICENSE_FA}",
                    fontSize = 13.sp, color = Nava.OnSurfaceVariant
                )
                ActionRow("منبع رسمی مدل", "TelegramMessenger/TinyASR") {
                    openUrl(TinyAsrModel.SOURCE_URL)
                }
            }

            feedback?.let {
                Text(it, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Nava.PrimaryContainer)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ActionRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
            .clickable(role = Role.Button) { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
            Text(subtitle, fontSize = 12.sp, color = Nava.OnSurfaceVariant)
        }
        Text("›", fontSize = 22.sp, color = Nava.Primary)
    }
}

private fun formatMb(bytes: Long): String =
    String.format(Locale.US, "%.1f MB", bytes / 1_000_000.0)

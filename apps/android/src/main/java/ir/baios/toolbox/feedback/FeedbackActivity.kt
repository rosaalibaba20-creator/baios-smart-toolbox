package ir.baios.toolbox.feedback

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.AppVersion
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.nava.navaInset

/**
 * بازخورد و گزارش اشکال (کاملاً محلی روی گوشی):
 * کاربر بازخورد یا اشکال را روی گوشی ثبت می‌کند و پیش‌نمایش دقیق متن را
 * پیش از هر اشتراک‌گذاری دستی یا کپی می‌بیند. هیچ ارسال خودکاری وجود ندارد.
 */
class FeedbackActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                FeedbackScreen(onBack = { finish() })
            }
        }
    }
}

@Composable
private fun FeedbackScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val appVersion = remember(context) { AppVersion.label(context) }

    var kind by rememberSaveable { mutableStateOf(FeedbackKind.BUG) }
    var section by rememberSaveable { mutableStateOf("خانه") }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var drafts by remember { mutableStateOf(FeedbackStore.load(context)) }
    var previewText by rememberSaveable { mutableStateOf<String?>(null) }
    var statusMessage by rememberSaveable { mutableStateOf<String?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "بازخورد و گزارش اشکال",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.OnSurface
                    )
                    Text(
                        "ثبت محلی روی گوشی • بدون ارسال خودکار",
                        fontSize = 12.sp,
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("نوع گزارش", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeedbackKind.entries.forEach { item ->
                        val selected = kind == item
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (selected) Nava.PrimaryContainer else Nava.SurfaceContainer.copy(alpha = 0.65f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { kind = item }
                        ) {
                            Text(
                                item.labelFa,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) Nava.OnPrimaryContainer else Nava.OnSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Text("بخش مرتبط", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeedbackOps.sections.forEach { sec ->
                        val selected = section == sec
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (selected) Nava.PrimaryContainer else Nava.SurfaceContainer.copy(alpha = 0.65f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { section = sec }
                        ) {
                            Text(
                                sec,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) Nava.OnPrimaryContainer else Nava.OnSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Box(Modifier.fillMaxWidth().navaInset(16).padding(horizontal = 8.dp)) {
                    TextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        placeholder = { Text("عنوان کوتاه...", fontSize = 13.sp, color = Nava.OnSurfaceVariant) },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Nava.OnSurface,
                            unfocusedTextColor = Nava.OnSurface,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            cursorColor = Nava.PrimaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Box(Modifier.fillMaxWidth().navaInset(16).padding(horizontal = 8.dp)) {
                    TextField(
                        value = description,
                        onValueChange = { description = it },
                        minLines = 3,
                        placeholder = { Text("توضیح بازخورد یا اشکال را اینجا بنویس...", fontSize = 13.sp, color = Nava.OnSurfaceVariant) },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Nava.OnSurface,
                            unfocusedTextColor = Nava.OnSurface,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            cursorColor = Nava.PrimaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (title.isBlank() && description.isBlank()) {
                                statusMessage = "ابتدا عنوان یا توضیح را بنویس."
                            } else {
                                previewText = FeedbackOps.buildPreviewText(kind, section, title, description, appVersion)
                                statusMessage = null
                            }
                        },
                        border = BorderStroke(1.dp, Nava.GlassBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("پیش‌نمایش متن", color = Nava.OnSurface, fontSize = 13.sp)
                    }
                    Button(
                        onClick = {
                            val today = JalaliCalendar.today().formatNumericFa()
                            val saved = FeedbackStore.saveDraft(context, kind, section, title, description, today)
                            if (saved == null) {
                                statusMessage = "ابتدا عنوان یا توضیح را بنویس."
                            } else {
                                drafts = FeedbackStore.load(context)
                                title = ""
                                description = ""
                                statusMessage = "روی گوشی ذخیره شد؛ هیچ ارسالی انجام نشده است."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Nava.PrimaryContainer),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ثبت روی گوشی", color = Nava.OnPrimaryContainer, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                statusMessage?.let { msg ->
                    Text(msg, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Nava.PrimaryContainer)
                }
            }

            if (drafts.isNotEmpty()) {
                Text(
                    "پیش‌نویس‌های ذخیره‌شده روی گوشی",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Nava.Primary
                )
                Column(
                    Modifier
                        .fillMaxWidth()
                        .navaGlass(22)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    drafts.forEach { d ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(d.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface, modifier = Modifier.weight(1f))
                                Text(d.kind.labelFa, fontSize = 11.sp, color = Nava.Primary)
                            }
                            Text("${d.section.ifBlank { "عمومی" }} • ${d.createdAtLabel}", fontSize = 11.sp, color = Nava.OnSurfaceVariant)
                            if (d.description.isNotBlank()) {
                                Text(d.description, fontSize = 12.sp, color = Nava.OnSurface, maxLines = 2)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    previewText = FeedbackOps.buildPreviewText(d.kind, d.section, d.title, d.description, appVersion)
                                }) {
                                    Text("پیش‌نمایش", color = Nava.PrimaryContainer, fontSize = 12.sp)
                                }
                                TextButton(onClick = {
                                    FeedbackStore.deleteDraft(context, d.id)
                                    drafts = FeedbackStore.load(context)
                                    statusMessage = "پیش‌نویس از روی گوشی حذف شد."
                                }) {
                                    Text("حذف", color = Nava.Secondary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            Text(
                "همه بازخوردها فقط روی همین گوشی ذخیره می‌شوند؛ هیچ ارسال خودکار، پیام، تماس، پرداخت، اتصال به مغازه یا ارسال به سرور وجود ندارد.",
                fontSize = 11.sp,
                color = Nava.OnSurfaceVariant,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    previewText?.let { text ->
        AlertDialog(
            onDismissRequest = { previewText = null },
            title = { Text("پیش‌نمایش متن گزارش") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "هیچ متنی خودکار ارسال نمی‌شود. پیش از هر اشتراک‌گذاری دستی، متن دقیق زیر را بررسی کن:",
                        fontSize = 12.sp
                    )
                    Text(text, fontSize = 13.sp, lineHeight = 20.sp)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("BAIOS Feedback", text))
                        statusMessage = "متن گزارش کپی شد؛ ارسالی انجام نشده است."
                        previewText = null
                    }) {
                        Text("کپی متن")
                    }
                    Button(onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "اشتراک‌گذاری دستی بازخورد"))
                        previewText = null
                    }) {
                        Text("اشتراک‌گذاری دستی")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { previewText = null }) {
                    Text("بستن")
                }
            }
        )
    }
}

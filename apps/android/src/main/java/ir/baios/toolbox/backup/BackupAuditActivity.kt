package ir.baios.toolbox.backup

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
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.LocalRoomStateStore

/** ممیزی پوشش پشتیبان‌گیری محلی؛ فقط نمایش و گزارش، بدون جابه‌جایی داده. */
class BackupAuditActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent { GlassScreen { BackupAuditScreen(onBack = { finish() }) } }
    }
}

@Composable
private fun BackupAuditScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var room by remember { mutableStateOf(LocalRoomStateStore.load(context).activeRoom) }
    var feedback by remember { mutableStateOf<String?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("ممیزی پشتیبان‌گیری محلی", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                    Text(
                        "کدام بخش‌ها در پشتیبان همین گوشی هستند و کدام نیستند؛ هیچ داده‌ای ارسال نمی‌شود.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant
                    )
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AppRoom.entries.forEach { candidate ->
                    val selected = room == candidate
                    TextButton(onClick = { room = candidate }) {
                        Text(
                            (if (selected) "✓ " else "") + candidate.titleFa,
                            color = if (selected) Nava.PrimaryContainer else Nava.Primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("خلاصه پوشش ${room.titleFa}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                BackupCoverageStatus.entries.forEach { status ->
                    Text(
                        "${status.titleFa}: ${LocalBackupOps.countFa(BackupAuditModel.countByStatus(room, status))} بخش",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant
                    )
                }
                Text(
                    "بازیابی فعلی ادغام غیرحذفی است: مقدارهای پشتیبان روی داده فعلی می‌نشیند و داده‌ای که در پشتیبان نیست حذف نمی‌شود؛ جایگزینی کامل انجام نمی‌شود.",
                    fontSize = 13.sp, color = Nava.OnSurfaceVariant
                )
            }
            BackupAuditModel.entries(room).forEach { entry ->
                Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(entry.titleFa, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                    Text(
                        entry.status.titleFa, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        color = if (entry.status == BackupCoverageStatus.IN_BACKUP) Nava.PrimaryContainer else Nava.Primary
                    )
                    Text("مسیر بازشدن: ${entry.routeFa}", fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                    Text(entry.reasonFa, fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                }
            }
            Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("گزارش آماده کپی", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                Text(BackupAuditModel.report(room), fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                TextButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText(
                        "ممیزی پشتیبان‌گیری بایوس", BackupAuditModel.report(room)
                    ))
                    feedback = "گزارش کپی شد؛ ارسال آن فقط با انتخاب خودت انجام می‌شود."
                }) { Text("کپی گزارش", color = Nava.Primary, fontWeight = FontWeight.Bold) }
            }
            feedback?.let { Text(it, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Nava.PrimaryContainer) }
            Spacer(Modifier.height(8.dp))
        }
    }
}

package ir.baios.toolbox.backup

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
import androidx.compose.material3.AlertDialog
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
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.LocalRoomStateStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Local-only «پشتیبان‌گیری و بازیابی» screen.
 * Backups require touch confirmation and stay strictly on-device per room.
 * Restore requires full preview plus explicit touch confirmation.
 * Zero server uploads, zero sharing, zero SMS, calls, payments, or shop connections.
 */
class LocalBackupActivity : ComponentActivity() {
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
                    LocalBackupScreen(
                        initialRoom = initialRoom,
                        businessActivated = roomState.businessActivated,
                        onBack = { finish() }
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_ROOM_ID = "ir.baios.toolbox.extra.BACKUP_ROOM_ID"
    }
}

@Composable
private fun LocalBackupScreen(
    initialRoom: AppRoom,
    businessActivated: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val dateFormat = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US) }

    var activeRoom by remember { mutableStateOf(initialRoom) }
    var backups by remember(activeRoom) { mutableStateOf(LocalBackupStore.list(context, activeRoom)) }
    var confirmCreate by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<BackupSnapshot?>(null) }
    var pendingDelete by remember { mutableStateOf<BackupSnapshot?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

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
                Text(
                    "پشتیبان‌گیری و بازیابی",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = Nava.OnSurface
                )
                Text(
                    "فقط روی همین گوشی — شخصی و کسب‌وکار کاملاً جدا",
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
                            .clickable {
                                activeRoom = room
                                feedback = null
                            }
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

        Column(
            Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "تهیه نسخه پشتیبان محلی (${activeRoom.titleFa})",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Nava.Primary
            )
            Text(
                "شامل یادداشت‌ها، یادآوری‌ها، تنظیمات، پروفایل محلی و تنظیم اعلان‌های همین فضا. هیچ داده‌ای به سرور، مغازه یا شخص دیگری ارسال نمی‌شود.",
                fontSize = 12.sp,
                color = Nava.OnSurfaceVariant
            )
            Button(
                onClick = { confirmCreate = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Nava.PrimaryContainer,
                    contentColor = Nava.OnPrimaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("ایجاد نسخه پشتیبان محلی", fontWeight = FontWeight.Bold)
            }
        }

        if (feedback != null) {
            Text(
                feedback.orEmpty(),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Nava.PrimaryContainer,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        Column(
            Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "نسخه‌های پشتیبان ذخیره‌شده (${LocalBackupOps.countFa(backups.size)})",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Nava.Primary
            )
            if (backups.isEmpty()) {
                Text(
                    "هنوز هیچ نسخه پشتیبانی در فضای ${activeRoom.titleFa} ساخته نشده است.",
                    fontSize = 13.sp,
                    color = Nava.OnSurfaceVariant
                )
            } else {
                backups.forEach { snap ->
                    val tsLabel = dateFormat.format(Date(snap.createdAtMillis))
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "پشتیبان محلی — ${LocalBackupOps.toPersianDigits(tsLabel)}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Nava.OnSurface
                        )
                        Text(
                            "فضا: ${snap.room.titleFa} • ${LocalBackupOps.countFa(snap.totalEntries)} مورد در ${LocalBackupOps.countFa(snap.nonEmptySectionCount)} بخش دارای داده",
                            fontSize = 12.sp,
                            color = Nava.OnSurfaceVariant
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { pendingRestore = snap },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Nava.PrimaryContainer,
                                    contentColor = Nava.OnPrimaryContainer
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("پیش‌نمایش و بازیابی", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = { pendingDelete = snap }) {
                                Text("حذف", color = Nava.Secondary)
                            }
                        }
                    }
                }
            }
        }

        Column(
            Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("حریم خصوصی و شفافیت", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
            Text(
                "محلی روی گوشی — هیچ ارسال به سرور، مغازه، پیام یا شخص دیگری وجود ندارد. داده‌های شخصی و کسب‌وکار کاملاً جدا پشتیبان‌گیری و بازیابی می‌شوند.",
                fontSize = 12.sp,
                color = Nava.OnSurfaceVariant
            )
        }

        Spacer(Modifier.height(8.dp))
    }

    if (confirmCreate) {
        AlertDialog(
            onDismissRequest = { confirmCreate = false },
            containerColor = Nava.SurfaceLow,
            titleContentColor = Nava.Primary,
            textContentColor = Nava.OnSurface,
            title = { Text("تأیید پشتیبان‌گیری محلی", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "یک نسخه پشتیبان جدید فقط از داده‌های روی گوشی در فضای «${activeRoom.titleFa}» ساخته و داخل همین گوشی ذخیره می‌شود. هیچ داده‌ای بیرون از گوشی ارسال نمی‌شود."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val snap = LocalBackupStore.createBackup(context, activeRoom)
                        backups = LocalBackupStore.list(context, activeRoom)
                        feedback = "نسخه پشتیبان محلی فضای ${activeRoom.titleFa} (${LocalBackupOps.countFa(snap.totalEntries)} مورد) روی گوشی ذخیره شد."
                        confirmCreate = false
                    }
                ) {
                    Text("تأیید و پشتیبان‌گیری", color = Nava.PrimaryContainer, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmCreate = false }) {
                    Text("انصراف", color = Nava.OnSurfaceVariant)
                }
            }
        )
    }

    pendingRestore?.let { snap ->
        val tsLabel = dateFormat.format(Date(snap.createdAtMillis))
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            containerColor = Nava.SurfaceLow,
            titleContentColor = Nava.Primary,
            textContentColor = Nava.OnSurface,
            title = { Text("پیش‌نمایش و تأیید بازیابی", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "فضا: ${snap.room.titleFa} — ${LocalBackupOps.toPersianDigits(tsLabel)}",
                        fontWeight = FontWeight.Bold,
                        color = Nava.OnSurface
                    )
                    LocalBackupOps.previewLines(snap).forEach { line ->
                        Text("• $line", fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                    }
                    Text(
                        "بازیابی به‌صورت ادغام است: کلیدهای موجود در پشتیبان جایگزین می‌شوند، کلیدهای خارج از پشتیبان باقی می‌مانند و داده فضای دیگر دست‌نخورده می‌ماند.",
                        fontSize = 12.sp,
                        color = Nava.Primary
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val ok = LocalBackupStore.restoreBackup(context, activeRoom, snap)
                        feedback = if (ok) {
                            "بازیابی فضای ${activeRoom.titleFa} با تأیید لمسی روی گوشی انجام شد."
                        } else {
                            "بازیابی انجام نشد؛ ناسازگاری فضا شناسایی شد."
                        }
                        pendingRestore = null
                    }
                ) {
                    Text("تأیید و بازیابی", color = Nava.PrimaryContainer, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) {
                    Text("انصراف", color = Nava.OnSurfaceVariant)
                }
            }
        )
    }

    pendingDelete?.let { snap ->
        val tsLabel = dateFormat.format(Date(snap.createdAtMillis))
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = Nava.SurfaceLow,
            titleContentColor = Nava.Secondary,
            textContentColor = Nava.OnSurface,
            title = { Text("حذف نسخه پشتیبان محلی", fontWeight = FontWeight.Bold) },
            text = {
                Text("آیا نسخه پشتیبان ${LocalBackupOps.toPersianDigits(tsLabel)} در فضای «${snap.room.titleFa}» حذف شود؟")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        backups = LocalBackupStore.deleteBackup(context, activeRoom, snap.id)
                        feedback = "نسخه پشتیبان انتخاب‌شده از فضای ${activeRoom.titleFa} حذف شد."
                        pendingDelete = null
                    }
                ) {
                    Text("تأیید و حذف", color = Nava.Secondary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("انصراف", color = Nava.OnSurfaceVariant)
                }
            }
        )
    }
}

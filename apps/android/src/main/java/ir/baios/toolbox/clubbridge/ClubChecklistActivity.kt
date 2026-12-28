package ir.baios.toolbox.clubbridge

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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.ui.AuroraPalette

private val ClubBg = AuroraPalette.Ink
private val ClubCard = AuroraPalette.ReadingPanel
private val ClubDeep = AuroraPalette.Inset
private val ClubGold = AuroraPalette.Lime
private val ClubSoftText = AuroraPalette.Text
private val ClubSaved = AuroraPalette.PaleLime

private data class PendingStepToggle(
    val step: ClubChecklistStep,
    val targetDone: Boolean
)

/**
 * Local-only business screen for «چک‌لیست نمونه و پل باشگاه».
 * Lets the shop owner check off preparation steps, add local notes, view progress, and preview
 * the demo-only club bridge strictly on-device.
 * Zero real customer data, real membership, messages, calls, payments, shop connections, or server uploads.
 */
class ClubChecklistActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                ClubChecklistScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun ClubChecklistScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ClubChecklistContent(context = context, onBack = onBack)
    }
}

@Composable
private fun ClubChecklistContent(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var steps by remember { mutableStateOf(LocalClubChecklistStore.load(context)) }
    var pendingToggle by remember { mutableStateOf<PendingStepToggle?>(null) }
    var editingNoteStep by remember { mutableStateOf<ClubChecklistStep?>(null) }
    var showBridgePreview by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val preview = remember(steps) { ClubChecklistOps.bridgePreview(steps) }

    Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "چک‌لیست نمونه و پل باشگاه (نمایشی)",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = ClubGold
                    )
                    Text(
                        "مراحل آماده‌سازی باشگاه مشتریان با تیک لمسی، یادداشت محلی و پیش‌نمایش پل باشگاه.",
                        fontSize = 12.sp,
                        color = ClubSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = ClubGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ClubGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, ClubGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی و جدا از بخش شخصی — هیچ داده واقعی مشتری، عضویت واقعی، پیام، تماس، پرداخت، اتصال به مغازه یا ارسال به سروری وجود ندارد. همه گام‌ها و یادداشت‌ها فقط روی همین گوشی ذخیره می‌شوند.",
                    color = ClubGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            BridgeSummaryCard(
                preview = preview,
                onOpenPreview = { showBridgePreview = true }
            )

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ClubDeep,
                    border = BorderStroke(1.dp, ClubGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            steps.forEach { step ->
                ChecklistStepCard(
                    step = step,
                    onRequestToggle = { targetDone ->
                        pendingToggle = PendingStepToggle(step, targetDone)
                    },
                    onEditNote = { editingNoteStep = step }
                )
            }

            OutlinedButton(
                onClick = { showResetConfirm = true },
                border = BorderStroke(1.dp, ClubGold.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("بازنشانی چک‌لیست نمایشی", color = ClubGold, fontSize = 13.sp)
            }
        }
    }

    pendingToggle?.let { req ->
        AlertDialog(
            onDismissRequest = { pendingToggle = null },
            title = {
                Text(if (req.targetDone) "تأیید لمسی تکمیل گام (نمایشی)" else "تأیید لمسی بازگردانی گام (نمایشی)")
            },
            text = {
                Text(
                    "آیا وضعیت گام «${req.step.title}» روی همین گوشی به " +
                        (if (req.targetDone) "«انجام‌شده»" else "«انجام‌نشده»") +
                        " تغییر کند؟\n\nهیچ داده یا عضویتی به سرور ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalClubChecklistStore.setStepDone(context, req.step.id, req.targetDone)
                        steps = LocalClubChecklistStore.load(context)
                        feedback = "وضعیت «${req.step.title}» با تأیید لمسی به‌روز شد."
                        pendingToggle = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClubGold)
                ) {
                    Text("تأیید و ذخیره", color = ClubBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingToggle = null }) { Text("انصراف") }
            }
        )
    }

    editingNoteStep?.let { step ->
        StepNoteDialog(
            step = step,
            onDismiss = { editingNoteStep = null },
            onConfirm = { newNote ->
                LocalClubChecklistStore.setStepNote(context, step.id, newNote)
                steps = LocalClubChecklistStore.load(context)
                feedback = "یادداشت گام «${step.title}» روی همین گوشی ذخیره شد."
                editingNoteStep = null
            }
        )
    }

    if (showBridgePreview) {
        AlertDialog(
            onDismissRequest = { showBridgePreview = false },
            title = { Text("پیش‌نمایش پل باشگاه (نمایشی و محلی)") },
            text = {
                Text(
                    "وضعیت پل: ${preview.statusTitleFa}\n" +
                        "پیشرفت چک‌لیست: ${ClubChecklistOps.countLabel(preview.completedCount)} از " +
                        "${ClubChecklistOps.countLabel(preview.totalCount)} گام " +
                        "(${ClubChecklistOps.percentLabel(preview.progressPercent)})\n\n" +
                        "${preview.summaryFa}\n\n" +
                        "تأکید: هیچ عضویت واقعی، داده واقعی مشتری، پیام، تماس، پرداخت یا اتصال به سروری برقرار نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = { showBridgePreview = false },
                    colors = ButtonDefaults.buttonColors(containerColor = ClubGold)
                ) {
                    Text("متوجه شدم", color = ClubBg)
                }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("تأیید لمسی بازنشانی چک‌لیست") },
            text = {
                Text("آیا همه گام‌ها و یادداشت‌های نمایشی به حالت اولیه بازگردند؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        steps = LocalClubChecklistStore.resetDemo(context)
                        feedback = "چک‌لیست نمایشی به حالت اولیه بازگشت."
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                ) {
                    Text("تأیید و بازنشانی", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun BridgeSummaryCard(
    preview: ClubBridgePreview,
    onOpenPreview: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ClubCard),
        border = BorderStroke(1.5.dp, ClubGold.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("پل باشگاه (نمایشی)", color = ClubGold, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(preview.statusTitleFa, color = ClubSaved, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    ClubChecklistOps.percentLabel(preview.progressPercent),
                    color = ClubGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            LinearProgressIndicator(
                progress = { preview.progressPercent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = ClubGold,
                trackColor = ClubDeep
            )

            Text(
                "${ClubChecklistOps.countLabel(preview.completedCount)} از " +
                    "${ClubChecklistOps.countLabel(preview.totalCount)} گام تکمیل شده — ${preview.summaryFa}",
                color = ClubSoftText,
                fontSize = 12.sp
            )

            Button(
                onClick = onOpenPreview,
                colors = ButtonDefaults.buttonColors(containerColor = ClubGold),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("بازکردن پیش‌نمایش پل باشگاه (نمایشی)", color = ClubBg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun ChecklistStepCard(
    step: ClubChecklistStep,
    onRequestToggle: (Boolean) -> Unit,
    onEditNote: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ClubCard),
        border = BorderStroke(1.3.dp, (if (step.done) ClubSaved else ClubGold).copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Checkbox(
                    checked = step.done,
                    onCheckedChange = { onRequestToggle(it) },
                    colors = CheckboxDefaults.colors(
                        checkedColor = ClubGold,
                        checkmarkColor = ClubBg,
                        uncheckedColor = ClubSoftText
                    )
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        step.title,
                        color = if (step.done) ClubSaved else Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(step.description, color = ClubSoftText, fontSize = 12.sp)
                }
                if (step.isDemo) {
                    Surface(shape = RoundedCornerShape(8.dp), color = ClubGold.copy(alpha = 0.22f)) {
                        Text(
                            CLUB_DEMO_LABEL,
                            color = ClubGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (step.note.isNotBlank()) {
                Surface(shape = RoundedCornerShape(10.dp), color = ClubDeep, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "یادداشت: ${step.note}",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            OutlinedButton(
                onClick = onEditNote,
                border = BorderStroke(1.dp, ClubGold.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (step.note.isBlank()) "افزودن یادداشت محلی" else "ویرایش یادداشت محلی",
                    color = ClubGold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun StepNoteDialog(
    step: ClubChecklistStep,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var note by remember(step.id) { mutableStateOf(step.note) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تأیید لمسی یادداشت گام") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(step.title, fontWeight = FontWeight.Bold, color = ClubGold)
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(CLUB_MAX_NOTE) },
                    label = { Text("یادداشت کوتاه روی گوشی") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "یادداشت فقط روی همین گوشی ذخیره می‌شود و ارسال نمی‌شود.",
                    fontSize = 11.sp,
                    color = ClubSoftText
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(note) },
                colors = ButtonDefaults.buttonColors(containerColor = ClubGold)
            ) {
                Text("تأیید و ذخیره", color = ClubBg)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

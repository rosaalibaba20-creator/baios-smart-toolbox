package ir.baios.toolbox.returning

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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

/**
 * Local demo screen for «پیگیری مشتری برگشتی» inside the BUSINESS room.
 * Drafts follow-up messages strictly on-device and requires explicit owner touch
 * confirmation before marking a draft as locally approved (never sent).
 * Zero real customer data, SMS, calls, payments, shop connections, or server uploads.
 */
class ReturningCustomersActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    ReturningCustomersScreen(onBack = { finish() })
                }
            }
        }
    }
}

@Composable
private fun ReturningCustomersScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var items by remember { mutableStateOf(LocalReturningCustomersStore.load(context)) }
    var pendingApprove by remember { mutableStateOf<ReturningCustomer?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val pendingCount = items.count { it.status == ReturningFollowUpStatus.PENDING }
    val approvedCount = items.count { it.status == ReturningFollowUpStatus.APPROVED }
    val skippedCount = items.count { it.status == ReturningFollowUpStatus.SKIPPED }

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
                    "پیگیری مشتری برگشتی",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = Nava.OnSurface
                )
                Text(
                    "اتاق کسب‌وکار — نمایشی و محلی روی گوشی، بدون ارسال خودکار",
                    fontSize = 13.sp,
                    color = Nava.OnSurfaceVariant
                )
            }
            TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
        }

        Column(
            Modifier.fillMaxWidth().navaGlass(22).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "شفافیت و حریم خصوصی",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Nava.Primary
            )
            Text(
                "نمایشی — متن پیگیری فقط آماده می‌شود و صاحب مغازه پیش از هر اقدام آن را می‌بیند و با لمس تأیید می‌کند. هیچ پیام، تماس، پرداخت، داده واقعی، اتصال به مغازه یا ارسال به سرور وجود ندارد. داده‌های شخصی و کسب‌وکار کاملاً جدا هستند.",
                fontSize = 12.sp,
                color = Nava.OnSurfaceVariant
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "در انتظار: ${ReturningCustomersOps.countFa(pendingCount)}",
                    fontSize = 12.sp,
                    color = Nava.Primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "تأیید‌شده محلی: ${ReturningCustomersOps.countFa(approvedCount)}",
                    fontSize = 12.sp,
                    color = Nava.PrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "رد‌شده: ${ReturningCustomersOps.countFa(skippedCount)}",
                    fontSize = 12.sp,
                    color = Nava.OnSurfaceVariant
                )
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

        items.forEach { customer ->
            ReturningCustomerCard(
                customer = customer,
                onDraftChange = { newText ->
                    val updated = ReturningCustomersOps.updateDraft(items, customer.id, newText)
                    items = updated
                    LocalReturningCustomersStore.save(context, updated)
                },
                onPreviewApprove = { pendingApprove = customer },
                onSkip = {
                    val updated = ReturningCustomersOps.skipLocal(items, customer.id)
                    items = updated
                    LocalReturningCustomersStore.save(context, updated)
                    feedback = "پیگیری «${customer.nameFa}» روی گوشی رد شد."
                },
                onReset = {
                    val updated = ReturningCustomersOps.resetPending(items, customer.id)
                    items = updated
                    LocalReturningCustomersStore.save(context, updated)
                    feedback = "وضعیت «${customer.nameFa}» به انتظار بررسی برگشت."
                }
            )
        }

        Spacer(Modifier.height(8.dp))
    }

    pendingApprove?.let { customer ->
        AlertDialog(
            onDismissRequest = { pendingApprove = null },
            containerColor = Nava.SurfaceLow,
            titleContentColor = Nava.Primary,
            textContentColor = Nava.OnSurface,
            title = { Text("پیش‌نمایش و تأیید لمسی متن پیگیری", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(customer.nameFa, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                    Text(
                        customer.draftMessageFa,
                        color = Nava.OnSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Nava.SurfaceContainer.copy(alpha = 0.65f))
                            .padding(10.dp)
                    )
                    Text(
                        "توجه: این تأیید فقط روی همین گوشی ثبت می‌شود. هیچ پیامک، تماس یا ارسالی انجام نمی‌شود.",
                        fontSize = 12.sp,
                        color = Nava.OnSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updated = ReturningCustomersOps.approveLocal(items, customer.id)
                        items = updated
                        LocalReturningCustomersStore.save(context, updated)
                        feedback = "متن پیگیری «${customer.nameFa}» با تأیید لمسی فقط روی گوشی ذخیره شد (ارسال نشده)."
                        pendingApprove = null
                    }
                ) {
                    Text("تأیید محلی (بدون ارسال)", color = Nava.PrimaryContainer, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingApprove = null }) {
                    Text("انصراف", color = Nava.OnSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun ReturningCustomerCard(
    customer: ReturningCustomer,
    onDraftChange: (String) -> Unit,
    onPreviewApprove: () -> Unit,
    onSkip: () -> Unit,
    onReset: () -> Unit
) {
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Nava.OnSurface,
        unfocusedTextColor = Nava.OnSurface,
        focusedBorderColor = Nava.Primary,
        unfocusedBorderColor = Nava.OutlineVariant,
        focusedLabelColor = Nava.Primary,
        unfocusedLabelColor = Nava.OnSurfaceVariant,
        cursorColor = Nava.Primary
    )

    Column(
        Modifier.fillMaxWidth().navaGlass(22).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                customer.nameFa,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Nava.OnSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                RETURNING_DEMO_LABEL,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Nava.Primary
            )
        }
        Text(customer.lastVisitFa, fontSize = 13.sp, color = Nava.Primary)
        Text(customer.suggestionFa, fontSize = 12.sp, color = Nava.OnSurfaceVariant)
        Text(
            "وضعیت: ${customer.status.labelFa}",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = when (customer.status) {
                ReturningFollowUpStatus.APPROVED -> Nava.PrimaryContainer
                ReturningFollowUpStatus.PENDING -> Nava.Primary
                ReturningFollowUpStatus.SKIPPED -> Nava.OnSurfaceVariant
            }
        )

        OutlinedTextField(
            value = customer.draftMessageFa,
            onValueChange = { if (it.length <= RETURNING_MAX_DRAFT) onDraftChange(it) },
            label = { Text("پیش‌نویس متن پیگیری (فقط آماده می‌شود)") },
            maxLines = 4,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onPreviewApprove,
                enabled = customer.draftMessageFa.isNotBlank() && customer.status != ReturningFollowUpStatus.APPROVED,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Nava.PrimaryContainer,
                    contentColor = Nava.OnPrimaryContainer
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    if (customer.status == ReturningFollowUpStatus.APPROVED) "تأیید‌شده محلی ✓"
                    else "پیش‌نمایش و تأیید لمسی",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (customer.status == ReturningFollowUpStatus.PENDING) {
                TextButton(onClick = onSkip) {
                    Text("رد کردن", color = Nava.Secondary)
                }
            } else {
                TextButton(onClick = onReset) {
                    Text("بازگشت به انتظار", color = Nava.Primary)
                }
            }
        }
    }
}

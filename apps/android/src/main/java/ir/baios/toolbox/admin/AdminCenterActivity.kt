package ir.baios.toolbox.admin

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.businesssearch.AdminBusinessStore
import ir.baios.toolbox.businesssearch.LocalBusinessSearchActivity
import ir.baios.toolbox.club.SmartQrLoyaltyActivity
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.ui.AuroraPalette

private enum class AdminModule(val titleFa: String, val subtitleFa: String, val iconFa: String) {
    REVIEW("بررسی کسب‌وکارها", "منبع، اعتبار، تأیید و قرنطینه", "⌖"),
    LAB("داده و محیط آزمایش", "ثبت و جداسازی نمونه‌ها", "▦"),
    QR("نظارت QR باشگاه", "مشاهده وضعیت فنی، بدون داده مشتری", "QR"),
    AUDIT("دفتر رخدادها", "ثبت شاهد تغییرها", "◷")
}

/**
 * مرکز مدیریت داخل همان اپ؛ مرحله اول فقط آزمایشگاه ساختگی است.
 * مشتری در «شهر هوشمند من» هیچ دکمه مدیریت یا آزمایشگاه نمی‌بیند.
 */
class AdminCenterActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AdminCenterScreen(onBack = { finish() })
                }
            }
        }
    }
}

@Composable
private fun AdminCenterScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var module by remember { mutableStateOf<AdminModule?>(null) }
    var fixtures by remember { mutableStateOf(AdminCenterOps.fixtures()) }
    var audit by remember { mutableStateOf(AdminAuditStore.load(context)) }
    var pendingAction by remember {
        mutableStateOf<Pair<AdminReviewFixture, AdminReviewStatus>?>(null)
    }
    var reviewFilter by remember { mutableStateOf<AdminReviewStatus?>(null) }
    val previousLocalEntries = remember {
        AdminBusinessStore.load(context).count { !it.isTestSample }
    }

    fun record(actionFa: String, subjectFa: String) {
        audit = AdminAuditStore.append(
            context,
            AdminAuditEvent(actionFa, subjectFa, System.currentTimeMillis())
        )
    }

    pendingAction?.let { (item, status) ->
        AlertDialog(
            onDismissRequest = { pendingAction = null },
            title = { Text("تأیید تغییر آزمایشگاهی") },
            text = {
                Text(
                    "«${item.nameFa}» به وضعیت «${status.labelFa}» می‌رود. " +
                        "این فقط نمونه ساختگی است و هیچ فهرست واقعی تغییر نمی‌کند."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        fixtures = AdminCenterOps.transition(fixtures, item.id, status)
                        record(status.labelFa, item.nameFa)
                        pendingAction = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AuroraPalette.Lime)
                ) { Text("تأیید", color = AuroraPalette.Ink, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingAction = null }) { Text("انصراف") }
            }
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("بایوس • میز مدیریت", fontSize = 11.sp, color = Color(0xFF70E2CC))
                Text(
                    "مرکز مدیریت",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AuroraPalette.Text
                )
            }
            Text(
                "آزمایشگاه",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF70E2CC),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, Color(0xFF70E2CC), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            )
            TextButton(onClick = { if (module == null) onBack() else module = null }) {
                Text(if (module == null) "بازگشت" else "مرکز مدیریت", color = AuroraPalette.Gold)
            }
        }

        // هیروی سپر و مدار، مطابق مرجع دات؛ بدون تصویر بیرونی.
        Row(
            Modifier
                .fillMaxWidth()
                .height(118.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(AuroraPalette.Panel.copy(alpha = 0.94f))
                .border(1.dp, Color(0xFFBCA2ED).copy(alpha = 0.36f), RoundedCornerShape(24.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ShieldOrbitMark(Modifier.size(width = 82.dp, height = 86.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    "مدیریت محدود و امن",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF70E2CC)
                )
                Text(
                    "شهر، مرتب و قابل اعتماد",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AuroraPalette.Text
                )
                Text(
                    "ساخت آزمایش؛ بدون دسترسی مشتریان",
                    fontSize = 12.sp,
                    color = AuroraPalette.Muted
                )
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminCountCard(
                AdminCenterOps.count(fixtures, AdminReviewStatus.PENDING),
                "منتظر بررسی",
                AuroraPalette.Gold,
                Modifier.weight(1f)
            )
            AdminCountCard(
                AdminCenterOps.count(fixtures, AdminReviewStatus.APPROVED),
                "تأیید آزمایشگاهی",
                AuroraPalette.Lime,
                Modifier.weight(1f)
            )
            AdminCountCard(
                AdminCenterOps.count(fixtures, AdminReviewStatus.QUARANTINED),
                "قرنطینه",
                Color(0xFFFF8A8A),
                Modifier.weight(1f)
            )
        }
        Text(
            "همدان • فضای مجاز • شمارها از نمونه‌های همین آزمایشگاه‌اند",
            fontSize = 11.sp,
            color = AuroraPalette.Muted
        )

        if (module == null) {
            Text(
                "ابزارهای مدیریتی",
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AuroraPalette.Text
            )
            AdminModule.entries.forEach { item ->
                AdminModuleRow(item) { module = item }
            }
            AdminNotice(
                "تأیید و تغییر صرفاً روی داده ساختگی. نقش معتبر، احراز هویت واقعی و اتصال هنوز فعال نیست؛ " +
                    "ثبت‌های قبلی روی گوشی ($previousLocalEntries مورد غیرتستی) حذف نشده‌اند و تا مجوز واقعی قفل‌اند."
            )
        } else {
            Text(
                module!!.titleFa,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AuroraPalette.Text
            )
            when (module) {
                AdminModule.REVIEW -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = reviewFilter == null,
                            onClick = { reviewFilter = null },
                            label = { Text("همه", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = reviewFilter == AdminReviewStatus.PENDING,
                            onClick = { reviewFilter = AdminReviewStatus.PENDING },
                            label = { Text("منتظر بررسی", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = reviewFilter == AdminReviewStatus.QUARANTINED,
                            onClick = { reviewFilter = AdminReviewStatus.QUARANTINED },
                            label = { Text("قرنطینه", fontSize = 12.sp) }
                        )
                    }
                    fixtures
                        .filter { reviewFilter == null || it.status == reviewFilter }
                        .forEach { item ->
                            AdminReviewCard(
                                item = item,
                                onAction = { status -> pendingAction = item to status }
                            )
                        }
                }
                AdminModule.LAB -> {
                    AdminNotice(
                        "آزمایشگاه از نمای اصلی مشتری جداست. در آن فقط داده ساختگی دیده می‌شود؛ " +
                            "هیچ کسب‌وکار واقعی، پیام، سفارش یا پرداخت در کار نیست."
                    )
                    Button(
                        onClick = {
                            record("بازکردن آزمایشگاه شهر", "داده ساختگی")
                            context.startActivity(
                                Intent(context, LocalBusinessSearchActivity::class.java)
                                    .putExtra(LocalBusinessSearchActivity.EXTRA_LAB_ONLY, true)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraPalette.Lime),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text(
                            "بازکردن آزمایشگاه شهر هوشمند",
                            color = AuroraPalette.Ink,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                AdminModule.QR -> {
                    AdminNotice(
                        "نظارت مرکزی QR هنوز به سرور و نقش معتبر وصل نیست. اینجا داده مشتری دیده نمی‌شود؛ " +
                            "محیط فروشنده هر کسب‌وکار از ادمین مرکزی جداست و اختیار همان کسب‌وکار را دارد."
                    )
                    OutlinedButton(
                        onClick = {
                            context.startActivity(
                                Intent(context, SmartQrLoyaltyActivity::class.java)
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text("مشاهده محصول باشگاه QR", color = AuroraPalette.Gold)
                    }
                }
                AdminModule.AUDIT -> {
                    if (audit.isEmpty()) {
                        AdminNotice("هنوز رخداد آزمایشگاهی ثبت نشده است.")
                    } else {
                        audit.forEach { event ->
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(AuroraPalette.Panel)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    event.actionFa,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AuroraPalette.Text
                                )
                                Text(event.subjectFa, fontSize = 12.sp, color = AuroraPalette.Muted)
                            }
                        }
                    }
                }
                null -> Unit
            }
        }
    }
}

@Composable
private fun ShieldOrbitMark(modifier: Modifier = Modifier) {
    Canvas(modifier.semantics { contentDescription = "سپر و مدار مدیریت بایوس" }) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = Color(0xFF70E2CC).copy(alpha = 0.28f),
            radius = w * 0.46f,
            center = center,
            style = Stroke(width = 2f)
        )
        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.78f, h * 0.20f)
            lineTo(w * 0.74f, h * 0.55f)
            quadraticBezierTo(w * 0.70f, h * 0.80f, w * 0.50f, h * 0.94f)
            quadraticBezierTo(w * 0.30f, h * 0.80f, w * 0.26f, h * 0.55f)
            lineTo(w * 0.22f, h * 0.20f)
            close()
        }
        drawPath(shield, color = Color(0xFF342D60))
        drawPath(shield, color = Color(0xFF70E2CC), style = Stroke(width = 3f))
        drawLine(
            Color(0xFFD9F875),
            Offset(w * 0.38f, h * 0.50f),
            Offset(w * 0.47f, h * 0.60f),
            strokeWidth = 6f
        )
        drawLine(
            Color(0xFFD9F875),
            Offset(w * 0.47f, h * 0.60f),
            Offset(w * 0.64f, h * 0.36f),
            strokeWidth = 6f
        )
        drawCircle(Color(0xFFFFD580), radius = 5f, center = Offset(w * 0.88f, h * 0.28f))
        drawCircle(Color(0xFF70E2CC), radius = 4f, center = Offset(w * 0.12f, h * 0.72f))
    }
}

@Composable
private fun AdminCountCard(count: Int, labelFa: String, color: Color, modifier: Modifier) {
    Column(
        modifier
            .height(76.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(AuroraPalette.Panel)
            .border(1.dp, Color(0xFFBCA2ED).copy(alpha = 0.30f), RoundedCornerShape(18.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            count.toString(),
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
        Text(labelFa, fontSize = 11.sp, color = AuroraPalette.Muted, textAlign = TextAlign.Center)
    }
}

@Composable
private fun AdminModuleRow(item: AdminModule, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(75.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(AuroraPalette.Panel)
            .border(1.dp, Color(0xFFBCA2ED).copy(alpha = 0.30f), RoundedCornerShape(19.dp))
            .semantics {
                contentDescription = item.titleFa
                role = Role.Button
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(AuroraPalette.Raised),
            contentAlignment = Alignment.Center
        ) {
            Text(item.iconFa, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = AuroraPalette.Gold)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(item.titleFa, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AuroraPalette.Text)
            Text(item.subtitleFa, fontSize = 11.sp, color = AuroraPalette.Muted)
        }
        Text("‹", fontSize = 28.sp, color = AuroraPalette.Gold)
    }
}

@Composable
private fun AdminReviewCard(
    item: AdminReviewFixture,
    onAction: (AdminReviewStatus) -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(19.dp))
            .background(AuroraPalette.Panel)
            .border(1.dp, Color(0xFFBCA2ED).copy(alpha = 0.30f), RoundedCornerShape(19.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                item.nameFa,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = AuroraPalette.Text,
                modifier = Modifier.weight(1f)
            )
            Text(item.status.labelFa, fontSize = 11.sp, color = AuroraPalette.Gold)
        }
        Text(
            "${item.categoryFa} • ${item.neighborhoodFa}",
            fontSize = 12.sp,
            color = AuroraPalette.Muted
        )
        Text(
            "منبع: ${item.sourceFa} • ${AdminCenterOps.approveReasonFa(item)}",
            fontSize = 12.sp,
            color = AuroraPalette.Muted
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onAction(AdminReviewStatus.APPROVED) },
                enabled = AdminCenterOps.canApprove(item),
                colors = ButtonDefaults.buttonColors(containerColor = AuroraPalette.Lime),
                modifier = Modifier.weight(1f)
            ) { Text("تأیید", color = AuroraPalette.Ink, fontWeight = FontWeight.Bold) }
            OutlinedButton(
                onClick = { onAction(AdminReviewStatus.QUARANTINED) },
                modifier = Modifier.weight(1f)
            ) { Text("قرنطینه", color = AuroraPalette.Gold) }
            OutlinedButton(
                onClick = { onAction(AdminReviewStatus.HIDDEN) },
                modifier = Modifier.weight(1f)
            ) { Text("پنهان", color = AuroraPalette.Muted) }
        }
    }
}

@Composable
private fun AdminNotice(textFa: String) {
    Text(
        textFa,
        fontSize = 12.sp,
        color = AuroraPalette.Muted,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AuroraPalette.Panel.copy(alpha = 0.82f))
            .border(1.dp, Color(0xFFBCA2ED).copy(alpha = 0.28f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    )
}

package ir.baios.toolbox.tickets

import ir.baios.toolbox.ui.AuroraPalette

import ir.baios.toolbox.nava.GlassScreen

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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val CapBg = AuroraPalette.Ink
private val CapCard = AuroraPalette.ReadingPanel
private val CapDeep = AuroraPalette.Inset
private val CapGold = AuroraPalette.Lime
private val CapSoftText = AuroraPalette.Text
private val CapWarn = Color(0xFFFFD180)

class CapacityTicketActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                CapacityTicketScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun CapacityTicketScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var tickets by remember { mutableStateOf(LocalCapacityTicketStore.loadActiveTickets(context, nowMs).first) }
    var waitlist by remember { mutableStateOf(LocalCapacityTicketStore.loadWaitlist(context)) }
    var pendingClaim by remember { mutableStateOf<CapacityOffer?>(null) }
    var pendingWaitlist by remember { mutableStateOf<CapacityOffer?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    // Refresh countdown every second and automatically release expired no-show tickets.
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            val current = System.currentTimeMillis()
            nowMs = current
            val (active, releasedCount) = LocalCapacityTicketStore.loadActiveTickets(context, current)
            tickets = active
            if (releasedCount > 0) {
                feedback = "$releasedCount بلیت نیامده به دلیل پایان زمان نگه‌داری به‌صورت خودکار آزاد شد (نمایشی)."
            }
        }
    }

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
                        "بلیت ظرفیت زنده (نمایشی)",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = CapGold
                    )
                    Text(
                        "ظرفیت، کد کوتاه بلیت، نگه‌داری ۱۵ دقیقه‌ای و فهرست انتظار همگی محلی و نمایشی هستند.",
                        fontSize = 12.sp,
                        color = CapSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = CapGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CapGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, CapGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — هیچ پرداختی انجام نمی‌شود و هیچ داده‌ای به مغازه ارسال نمی‌شود. بلیت‌های نیامده پس از پایان نگه‌داری کوتاه خودکار آزاد می‌شوند.",
                    color = CapGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CapDeep,
                    border = BorderStroke(1.dp, CapGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            CapacityDemoCatalog.offers.forEach { offer ->
                val ticket = CapacityTicketOps.activeTicketForOffer(tickets, offer.id)
                val waitEntry = waitlist.firstOrNull { it.offerId == offer.id }
                val remaining = CapacityTicketOps.remainingSeats(offer, tickets)
                val isFull = CapacityTicketOps.isFull(offer, tickets)
                val booked = offer.capacity - remaining
                val progress = (booked.toFloat() / offer.capacity.toFloat()).coerceIn(0f, 1f)

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CapCard),
                    border = BorderStroke(
                        1.dp,
                        if (ticket != null) CapGold else Color.White.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                offer.title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(shape = RoundedCornerShape(8.dp), color = CapGold.copy(alpha = 0.22f)) {
                                Text(
                                    TICKET_DEMO_LABEL,
                                    color = CapGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text("${offer.shopName} • ${offer.priceLabel}", fontSize = 12.sp, color = CapSoftText)
                        Text("زمان پایان: ${offer.endsAt}", fontSize = 12.sp, color = CapWarn)

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "ظرفیت زنده نمایشی: $remaining نفر باقی‌مانده از ${offer.capacity} نفر",
                                fontSize = 13.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Medium
                            )
                            LinearProgressIndicator(
                                progress = { progress },
                                color = if (isFull) Color(0xFFE57373) else CapGold,
                                trackColor = CapDeep,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Text(
                            "نگه‌داری کوتاه بلیت: ${offer.holdMinutes} دقیقه (در صورت نیامدن خودکار آزاد می‌شود)",
                            fontSize = 11.sp,
                            color = CapSoftText
                        )

                        when {
                            ticket != null -> {
                                val leftSec = CapacityTicketOps.remainingHoldSeconds(ticket, nowMs)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CapDeep,
                                    border = BorderStroke(1.dp, CapGold),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            "بلیت یکتای شما (نمایشی): ${ticket.shortCode}",
                                            color = CapGold,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "زمان باقی‌مانده نگه‌داری: ${CapacityTicketOps.formatCountdown(leftSec)} — ذخیره فقط روی گوشی",
                                            color = Color(0xFFE5FFA4),
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        LocalCapacityTicketStore.releaseTicket(context, offer.id)
                                        tickets = LocalCapacityTicketStore.loadActiveTickets(context).first
                                        feedback = "بلیت ${ticket.shortCode} به‌صورت دستی آزاد شد (نمایشی)."
                                    },
                                    border = BorderStroke(1.dp, Color(0xFFE57373)),
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("آزاد کردن بلیت", color = Color(0xFFFFB4B4))
                                }
                            }
                            isFull && waitEntry != null -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CapDeep,
                                    border = BorderStroke(1.dp, CapWarn.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "در فهرست انتظار نمایشی هستید — نوبت ساختگی: ${waitEntry.position}",
                                        color = CapWarn,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        LocalCapacityTicketStore.leaveWaitlist(context, offer.id)
                                        waitlist = LocalCapacityTicketStore.loadWaitlist(context)
                                        feedback = "از فهرست انتظار نمایشی «${offer.title}» خارج شدید."
                                    },
                                    border = BorderStroke(1.dp, Color(0xFFE57373)),
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("خروج از فهرست انتظار", color = Color(0xFFFFB4B4))
                                }
                            }
                            isFull -> {
                                Button(
                                    onClick = { pendingWaitlist = offer },
                                    colors = ButtonDefaults.buttonColors(containerColor = CapWarn),
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("ظرفیت پر است — فهرست انتظار نمایشی", color = CapBg, fontSize = 12.sp)
                                }
                            }
                            else -> {
                                Button(
                                    onClick = { pendingClaim = offer },
                                    colors = ButtonDefaults.buttonColors(containerColor = CapGold),
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("قبول و صدور بلیت نمایشی", color = CapBg)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingClaim?.let { offer ->
        AlertDialog(
            onDismissRequest = { pendingClaim = null },
            title = { Text("تأیید لمسی صدور بلیت (نمایشی)") },
            text = {
                Text(
                    "آیا یک بلیت یکتا با کد کوتاه برای «${offer.title}» فقط روی گوشی صادر شود؟\n\n" +
                        "زمان نگه‌داری: ${offer.holdMinutes} دقیقه (در صورت نیامدن خودکار آزاد می‌شود). " +
                        "هیچ پرداختی انجام نمی‌شود و هیچ داده‌ای به مغازه ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val created = LocalCapacityTicketStore.claimTicket(context, offer)
                        tickets = LocalCapacityTicketStore.loadActiveTickets(context).first
                        feedback = if (created != null) {
                            "بلیت نمایشی روی گوشی صادر شد: کد کوتاه ${created.shortCode} (اعتبار نگه‌داری ${offer.holdMinutes} دقیقه)."
                        } else {
                            "امکان صدور بلیت جدید نیست."
                        }
                        pendingClaim = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CapGold)
                ) {
                    Text("تأیید و صدور", color = CapBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingClaim = null }) { Text("انصراف") }
            }
        )
    }

    pendingWaitlist?.let { offer ->
        AlertDialog(
            onDismissRequest = { pendingWaitlist = null },
            title = { Text("پیوستن به فهرست انتظار (نمایشی)") },
            text = {
                Text(
                    "ظرفیت «${offer.title}» تکمیل است. آیا نام نمایشی شما در فهرست انتظار محلی همین گوشی ثبت شود؟ هیچ داده‌ای ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val entry = LocalCapacityTicketStore.joinWaitlist(context, offer)
                        waitlist = LocalCapacityTicketStore.loadWaitlist(context)
                        feedback = if (entry != null) {
                            "در فهرست انتظار نمایشی ثبت شدید؛ نوبت ساختگی: ${entry.position}"
                        } else {
                            "قبلاً در فهرست انتظار هستید."
                        }
                        pendingWaitlist = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CapGold)
                ) {
                    Text("تأیید لمسی", color = CapBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingWaitlist = null }) { Text("انصراف") }
            }
        )
    }
}

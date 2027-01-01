package ir.baios.toolbox.deals

import ir.baios.toolbox.ui.AuroraPalette

import ir.baios.toolbox.nava.GlassScreen

import android.content.Intent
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
import androidx.compose.runtime.getValue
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

private val GroupBg = AuroraPalette.Ink
private val GroupCard = AuroraPalette.ReadingPanel
private val GroupDeep = AuroraPalette.Inset
private val GroupGold = AuroraPalette.Lime
private val GroupSoftText = AuroraPalette.Text

class GroupBuyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                GroupBuyScreen(
                    context = this,
                    onBack = { finish() },
                    onOpenNeeds = {
                        startActivity(Intent(this, NeedsActivity::class.java))
                    }
                )
            }
        }
    }
}

@Composable
private fun GroupBuyScreen(
    context: android.content.Context,
    onBack: () -> Unit,
    onOpenNeeds: () -> Unit
) {
    var joinedIds by remember { mutableStateOf(LocalDealsStore.joinedGroupBuyIds(context)) }
    var pendingJoin by remember { mutableStateOf<DemoGroupBuy?>(null) }
    var pendingLeave by remember { mutableStateOf<DemoGroupBuy?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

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
                        "خرید گروهی (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = GroupGold
                    )
                    Text(
                        "ظرفیت، شمارش شرکت‌کننده‌ها و زمان پایان همگی ساختگی و نمایشی هستند.",
                        fontSize = 12.sp,
                        color = GroupSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = GroupGold, fontSize = 15.sp)
                }
            }

            DealsDemoBanner(
                text = "نمایشی — بدون پرداخت، بدون ارسال داده به مغازه و با شمارش شرکت‌کننده ساختگی. پیوستن یا لغو فقط با تأیید لمسی روی گوشی ثبت می‌شود."
            )

            feedback?.let { message ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GroupDeep,
                    border = BorderStroke(1.dp, GroupGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        message,
                        color = Color.White,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenNeeds,
                border = BorderStroke(1.dp, GroupGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("باز کردن صفحه اعلام نیاز (نمایشی)", color = GroupGold)
            }

            DealsDemoCatalog.groupBuys.forEach { group ->
                val isJoined = group.id in joinedIds
                val count = NeedsGroupBuyStateOps.effectiveParticipants(group, joinedIds)
                val isFull = NeedsGroupBuyStateOps.isFullForNewJoin(group, joinedIds)
                val progress = (count.toFloat() / group.capacity.toFloat()).coerceIn(0f, 1f)

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = GroupCard),
                    border = BorderStroke(
                        1.dp,
                        if (isJoined) GroupGold else GroupGold.copy(alpha = 0.25f)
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
                                group.title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            DealsDemoTag()
                        }
                        Text(group.shopName, fontSize = 13.sp, color = GroupSoftText)
                        Text("قیمت تکی: ${group.unitPriceLabel}", fontSize = 12.sp, color = GroupSoftText)
                        Text("قیمت گروهی: ${group.groupPriceLabel}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GroupGold)
                        Text("زمان پایان: ${group.endsAt}", fontSize = 12.sp, color = Color(0xFFFFE082))

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "شرکت‌کننده ساختگی: $count از ${group.capacity} نفر (ظرفیت نمایشی)",
                                fontSize = 12.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Medium
                            )
                            LinearProgressIndicator(
                                progress = { progress },
                                color = if (count >= group.capacity) Color(0xFFE5FFA4) else GroupGold,
                                trackColor = GroupDeep,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Text("شرایط: ${group.terms}", fontSize = 12.sp, color = GroupSoftText)

                        when {
                            isJoined -> {
                                Text(
                                    "شما به‌صورت نمایشی در این گروه ثبت شده‌اید (بدون پرداخت).",
                                    fontSize = 12.sp,
                                    color = Color(0xFFE5FFA4),
                                    fontWeight = FontWeight.Medium
                                )
                                OutlinedButton(
                                    onClick = { pendingLeave = group },
                                    border = BorderStroke(1.dp, Color(0xFFE57373)),
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("لغو حضور نمایشی", color = Color(0xFFFFB4B4))
                                }
                            }
                            isFull -> {
                                Text(
                                    "ظرفیت نمایشی تکمیل شده است.",
                                    fontSize = 12.sp,
                                    color = Color(0xFFFFB4B4),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            else -> {
                                Button(
                                    onClick = { pendingJoin = group },
                                    colors = ButtonDefaults.buttonColors(containerColor = GroupGold),
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("قبول و پیوستن نمایشی", color = GroupBg)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingJoin?.let { group ->
        AlertDialog(
            onDismissRequest = { pendingJoin = null },
            title = { Text("تأیید لمسی پیوستن به خرید گروهی (نمایشی)") },
            text = {
                Text(
                    "آیا در «${group.title}» با قیمت گروهی ${group.groupPriceLabel} و زمان پایان ${group.endsAt} شرکت نمایشی کنید؟\n\n" +
                        "هیچ پرداختی انجام نمی‌شود و هیچ داده‌ای به مغازه ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalDealsStore.joinGroupBuy(context, group.id)
                        joinedIds = LocalDealsStore.joinedGroupBuyIds(context)
                        feedback = "حضور نمایشی شما روی گوشی ثبت شد: ${group.title} (بدون پرداخت و بدون ارسال داده)."
                        pendingJoin = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GroupGold)
                ) {
                    Text("تأیید لمسی (نمایشی)", color = GroupBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingJoin = null }) { Text("انصراف") }
            }
        )
    }

    pendingLeave?.let { group ->
        AlertDialog(
            onDismissRequest = { pendingLeave = null },
            title = { Text("لغو حضور نمایشی") },
            text = { Text("آیا حضور نمایشی شما در «${group.title}» لغو شود؟") },
            confirmButton = {
                Button(
                    onClick = {
                        LocalDealsStore.leaveGroupBuy(context, group.id)
                        joinedIds = LocalDealsStore.joinedGroupBuyIds(context)
                        feedback = "حضور نمایشی لغو شد: ${group.title}"
                        pendingLeave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                ) {
                    Text("تأیید و لغو", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingLeave = null }) { Text("انصراف") }
            }
        )
    }
}

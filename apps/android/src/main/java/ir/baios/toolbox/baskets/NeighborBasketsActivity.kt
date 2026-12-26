package ir.baios.toolbox.baskets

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

private val BaskBg = AuroraPalette.Ink
private val BaskCard = AuroraPalette.ReadingPanel
private val BaskDeep = AuroraPalette.Inset
private val BaskGold = AuroraPalette.Lime
private val BaskSoftText = AuroraPalette.Text
private val BaskWarn = Color(0xFFFFD180)

class NeighborBasketsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                NeighborBasketsScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun NeighborBasketsScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var joinedIds by remember { mutableStateOf(LocalNeighborBasketsStore.joinedIds(context)) }
    var pendingJoin by remember { mutableStateOf<NeighborBasket?>(null) }
    var pendingLeave by remember { mutableStateOf<NeighborBasket?>(null) }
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
                        "سبد همسایه‌ها (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = BaskGold
                    )
                    Text(
                        "سبدهای خرید مشترک محله؛ پیوستن و خروج فقط با تأیید لمسی و روی گوشی.",
                        fontSize = 12.sp,
                        color = BaskSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = BaskGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = BaskGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, BaskGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — همه سبدها، کالاها، قیمت‌ها، ظرفیت‌ها و زمان پایان ساختگی هستند. هیچ پرداختی انجام نمی‌شود و هیچ داده‌ای به مغازه ارسال نمی‌شود.",
                    color = BaskGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BaskDeep,
                    border = BorderStroke(1.dp, BaskGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            NeighborBasketsDemoCatalog.baskets.forEach { basket ->
                val isJoined = basket.id in joinedIds
                val count = NeighborBasketsOps.effectiveJoined(basket, joinedIds)
                val isFull = NeighborBasketsOps.isFullForNewJoin(basket, joinedIds)
                val progress = (count.toFloat() / basket.capacity.toFloat()).coerceIn(0f, 1f)

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = BaskCard),
                    border = BorderStroke(
                        1.dp,
                        if (isJoined) BaskGold else Color.White.copy(alpha = 0.14f)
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
                                basket.title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(shape = RoundedCornerShape(8.dp), color = BaskGold.copy(alpha = 0.22f)) {
                                Text(
                                    BASKET_DEMO_LABEL,
                                    color = BaskGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(basket.neighborhoodLabel, fontSize = 12.sp, color = BaskSoftText)

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = BaskDeep,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("کالاهای داخل سبد (نمایشی):", color = BaskGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(basket.items.joinToString(" • "), color = Color.White, fontSize = 12.sp)
                            }
                        }

                        Text("قیمت تکی: ${basket.regularPriceLabel}", fontSize = 12.sp, color = BaskSoftText)
                        Text("قیمت هر سهم در سبد: ${basket.pricePerShareLabel}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BaskGold)
                        Text("زمان پایان: ${basket.endsAt}", fontSize = 12.sp, color = BaskWarn)

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "ظرفیت سبد: $count از ${basket.capacity} نفر (نمایشی)",
                                fontSize = 12.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Medium
                            )
                            LinearProgressIndicator(
                                progress = { progress },
                                color = if (count >= basket.capacity) Color(0xFFE5FFA4) else BaskGold,
                                trackColor = BaskDeep,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Text("شرایط: ${basket.terms}", fontSize = 11.sp, color = BaskSoftText)

                        when {
                            isJoined -> {
                                Text(
                                    "شما به‌صورت نمایشی در این سبد هستید (فقط روی گوشی).",
                                    fontSize = 12.sp,
                                    color = Color(0xFFE5FFA4),
                                    fontWeight = FontWeight.Medium
                                )
                                OutlinedButton(
                                    onClick = { pendingLeave = basket },
                                    border = BorderStroke(1.dp, Color(0xFFE57373)),
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("خروج از سبد (نمایشی)", color = Color(0xFFFFB4B4))
                                }
                            }
                            isFull -> {
                                Text(
                                    "ظرفیت این سبد نمایشی تکمیل شده است.",
                                    fontSize = 12.sp,
                                    color = Color(0xFFFFB4B4),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            else -> {
                                Button(
                                    onClick = { pendingJoin = basket },
                                    colors = ButtonDefaults.buttonColors(containerColor = BaskGold),
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("پیوستن به سبد (نمایشی)", color = BaskBg)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingJoin?.let { basket ->
        AlertDialog(
            onDismissRequest = { pendingJoin = null },
            title = { Text("تأیید لمسی پیوستن به سبد (نمایشی)") },
            text = {
                Text(
                    "آیا در «${basket.title}» با قیمت ${basket.pricePerShareLabel} و زمان پایان ${basket.endsAt} به‌صورت نمایشی بپیوندید؟\n\n" +
                        "هیچ پرداختی انجام نمی‌شود و هیچ داده‌ای به مغازه ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborBasketsStore.join(context, basket.id)
                        joinedIds = LocalNeighborBasketsStore.joinedIds(context)
                        feedback = "پیوستن نمایشی فقط روی همین گوشی ثبت شد: ${basket.title}"
                        pendingJoin = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BaskGold)
                ) {
                    Text("تأیید لمسی", color = BaskBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingJoin = null }) { Text("انصراف") }
            }
        )
    }

    pendingLeave?.let { basket ->
        AlertDialog(
            onDismissRequest = { pendingLeave = null },
            title = { Text("تأیید لمسی خروج از سبد (نمایشی)") },
            text = { Text("آیا از «${basket.title}» به‌صورت نمایشی خارج شوید؟") },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborBasketsStore.leave(context, basket.id)
                        joinedIds = LocalNeighborBasketsStore.joinedIds(context)
                        feedback = "خروج نمایشی فقط روی همین گوشی ثبت شد: ${basket.title}"
                        pendingLeave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                ) {
                    Text("تأیید و خروج", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingLeave = null }) { Text("انصراف") }
            }
        )
    }
}

package ir.baios.toolbox.trust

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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

private val TrustBg = AuroraPalette.Ink
private val TrustCard = AuroraPalette.ReadingPanel
private val TrustDeep = AuroraPalette.Inset
private val TrustGold = AuroraPalette.Lime
private val TrustSoftText = AuroraPalette.Text

class TrustReceiptsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                TrustReceiptsScreen(
                    context = this,
                    onBack = { finish() },
                    onOpenMap = {
                        startActivity(Intent(this, NeighborhoodMapActivity::class.java))
                    }
                )
            }
        }
    }
}

@Composable
private fun TrustReceiptsScreen(
    context: android.content.Context,
    onBack: () -> Unit,
    onOpenMap: () -> Unit
) {
    var receipts by remember { mutableStateOf(LocalTrustReceiptsStore.loadReceipts(context)) }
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
                        "رسید اعتماد (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TrustGold
                    )
                    Text(
                        "برای هر پیشنهاد قبول‌شده نمایشی، یک رسید روشن فقط روی گوشی ساخته می‌شود.",
                        fontSize = 12.sp,
                        color = TrustSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = TrustGold, fontSize = 15.sp)
                }
            }

            TrustDemoBanner(
                text = "نمایشی — بدون پرداخت واقعی و بدون ارسال هیچ داده‌ای به مغازه. همه رسیدها فقط روی حافظه همین گوشی نگهداری می‌شوند."
            )

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TrustDeep,
                    border = BorderStroke(1.dp, TrustGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpenMap,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = TrustGold)
                ) {
                    Text("نقشه محله (نمایشی)", color = TrustBg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        val sample = TrustDemoCatalog.knownQuoteReceipts.values
                            .firstOrNull { candidate -> receipts.none { it.id == candidate.id } }
                        if (sample != null) {
                            LocalTrustReceiptsStore.addDemoReceipt(context, sample)
                            receipts = LocalTrustReceiptsStore.loadReceipts(context)
                            feedback = "رسید نمایشی جدید فقط روی گوشی ساخته شد: ${sample.offerTitle}"
                        } else {
                            feedback = "همه رسیدهای نمونه فعلی روی گوشی نمایش داده شده‌اند."
                        }
                    },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, TrustGold)
                ) {
                    Text("افزودن رسید نمونه", color = TrustGold, fontSize = 13.sp)
                }
            }

            Text(
                "رسیدهای ذخیره‌شده روی گوشی (${receipts.size} مورد نمایشی)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            receipts.forEach { receipt ->
                ReceiptCard(receipt)
            }
        }
    }
}

@Composable
private fun ReceiptCard(receipt: TrustReceipt) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = TrustCard),
        border = BorderStroke(1.dp, TrustGold.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(receipt.shopName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                TrustDemoTag()
            }
            Text(receipt.offerTitle, fontSize = 14.sp, color = TrustGold, fontWeight = FontWeight.SemiBold)
            Text("قیمت: ${receipt.priceLabel}", fontSize = 13.sp, color = Color.White)
            Text("تاریخ پایان: ${receipt.expiresAt}", fontSize = 12.sp, color = Color(0xFFFFE082))
            Text("شرایط: ${receipt.terms}", fontSize = 12.sp, color = TrustSoftText)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = TrustDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "کد رسید نمایشی: ${receipt.id} • ${receipt.issuedAtLabel}",
                    fontSize = 11.sp,
                    color = TrustSoftText,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}

@Composable
internal fun TrustDemoBanner(text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TrustGold.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, TrustGold.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text, color = TrustGold, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
    }
}

@Composable
internal fun TrustDemoTag() {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = TrustGold.copy(alpha = 0.22f)
    ) {
        Text(
            TRUST_DEMO_LABEL,
            color = TrustGold,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

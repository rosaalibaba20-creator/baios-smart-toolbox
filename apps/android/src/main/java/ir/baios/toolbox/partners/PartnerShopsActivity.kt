package ir.baios.toolbox.partners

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

private val PartBg = AuroraPalette.Ink
private val PartCard = AuroraPalette.ReadingPanel
private val PartDeep = AuroraPalette.Inset
private val PartGold = AuroraPalette.Lime
private val PartSoftText = AuroraPalette.Text
private val PartWarn = Color(0xFFFFD180)

class PartnerShopsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                PartnerShopsScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun PartnerShopsScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var savedIds by remember { mutableStateOf(LocalPartnerShopsStore.savedIds(context)) }
    var pendingSave by remember { mutableStateOf<PartnerShopPair?>(null) }
    var pendingRemove by remember { mutableStateOf<PartnerShopPair?>(null) }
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
                        "مغازه‌های مکمل (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = PartGold
                    )
                    Text(
                        "جفت‌های مکمل محله با دلیل روشن و پیشنهاد مشترک؛ ذخیره فقط روی گوشی.",
                        fontSize = 12.sp,
                        color = PartSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = PartGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PartGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, PartGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — همه جفت‌های مغازه مکمل، دلیل‌ها و پیشنهادهای مشترک مصنوعی هستند. ذخیره فقط با تأیید لمسی و روی همین گوشی انجام می‌شود و هیچ داده‌ای به مغازه نمی‌رود.",
                    color = PartGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PartDeep,
                    border = BorderStroke(1.dp, PartGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            Text(
                "جفت‌های ذخیره شده روی گوشی: ${savedIds.size} مورد نمایشی",
                fontSize = 13.sp,
                color = PartSoftText
            )

            PartnerShopsDemoCatalog.pairs.forEach { pair ->
                val isSaved = pair.id in savedIds
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PartCard),
                    border = BorderStroke(
                        1.dp,
                        if (isSaved) PartGold else Color.White.copy(alpha = 0.14f)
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
                                "${pair.shopA}  +  ${pair.shopB}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(shape = RoundedCornerShape(8.dp), color = PartGold.copy(alpha = 0.22f)) {
                                Text(
                                    PARTNER_DEMO_LABEL,
                                    color = PartGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PartDeep,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("دلیل مکمل بودن:", color = PartGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(pair.reason, color = Color.White, fontSize = 12.sp)
                            }
                        }

                        Text(pair.jointOfferTitle, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PartGold)
                        Text("تاریخ پایان: ${pair.expiresAt}", fontSize = 12.sp, color = PartWarn)
                        Text("شرایط: ${pair.jointOfferTerms}", fontSize = 11.sp, color = PartSoftText)

                        if (isSaved) {
                            Text(
                                "ذخیره‌شده روی گوشی (نمایشی).",
                                fontSize = 12.sp,
                                color = Color(0xFFE5FFA4),
                                fontWeight = FontWeight.Medium
                            )
                            OutlinedButton(
                                onClick = { pendingRemove = pair },
                                border = BorderStroke(1.dp, Color(0xFFE57373)),
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("حذف از ذخیره‌ها", color = Color(0xFFFFB4B4))
                            }
                        } else {
                            Button(
                                onClick = { pendingSave = pair },
                                colors = ButtonDefaults.buttonColors(containerColor = PartGold),
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("ذخیره پیشنهاد مشترک", color = PartBg)
                            }
                        }
                    }
                }
            }
        }
    }

    pendingSave?.let { pair ->
        AlertDialog(
            onDismissRequest = { pendingSave = null },
            title = { Text("تأیید لمسی ذخیره پیشنهاد مشترک (نمایشی)") },
            text = {
                Text(
                    "آیا پیشنهاد مشترک «${pair.shopA} + ${pair.shopB}» فقط روی همین گوشی ذخیره شود؟\n\n" +
                        "هیچ داده‌ای به هیچ مغازه‌ای ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalPartnerShopsStore.save(context, pair.id)
                        savedIds = LocalPartnerShopsStore.savedIds(context)
                        feedback = "پیشنهاد مشترک نمایشی فقط روی گوشی ذخیره شد: ${pair.shopA} + ${pair.shopB}"
                        pendingSave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PartGold)
                ) {
                    Text("تأیید و ذخیره", color = PartBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSave = null }) { Text("انصراف") }
            }
        )
    }

    pendingRemove?.let { pair ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text("تأیید لمسی حذف از ذخیره‌ها (نمایشی)") },
            text = { Text("آیا «${pair.shopA} + ${pair.shopB}» از فهرست ذخیره همین گوشی حذف شود؟") },
            confirmButton = {
                Button(
                    onClick = {
                        LocalPartnerShopsStore.remove(context, pair.id)
                        savedIds = LocalPartnerShopsStore.savedIds(context)
                        feedback = "پیشنهاد مشترک نمایشی از گوشی حذف شد: ${pair.shopA} + ${pair.shopB}"
                        pendingRemove = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                ) {
                    Text("تأیید و حذف", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) { Text("انصراف") }
            }
        )
    }
}

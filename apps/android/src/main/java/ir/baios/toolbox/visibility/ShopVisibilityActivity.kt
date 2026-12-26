package ir.baios.toolbox.visibility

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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

private val VisBg = AuroraPalette.Ink
private val VisCard = AuroraPalette.ReadingPanel
private val VisDeep = AuroraPalette.Inset
private val VisGold = AuroraPalette.Lime
private val VisSoftText = AuroraPalette.Text
private val VisGreen = AuroraPalette.PaleLime
private val VisRed = Color(0xFFFFB4B4)

class ShopVisibilityActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                ShopVisibilityScreen(onBack = { finish() })
            }
        }
    }
}

@Composable
private fun ShopVisibilityScreen(onBack: () -> Unit) {
    var consentSample by remember { mutableStateOf(ConsentGateSample()) }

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
                        "مغازه چه می‌بیند و چه نمی‌بیند؟",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = VisGold
                    )
                    Text(
                        "شفافیت ساده و نمایشی درباره حریم خصوصی شما.",
                        fontSize = 12.sp,
                        color = VisSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = VisGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = VisGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, VisGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — هیچ داده‌ای به مغازه یا سرور ارسال نمی‌شود. همه عددها ساختگی و کلی هستند و عددهای خیلی کوچک (کمتر از ۵ نفر) دقیق نشان داده نمی‌شوند.",
                    color = VisGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            // Two clear side-by-side columns: «مغازه می‌بیند» and «مغازه نمی‌بیند»
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Column 1: What the shop sees (aggregate only)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = VisCard),
                    border = BorderStroke(1.dp, VisGreen.copy(alpha = 0.55f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "مغازه می‌بیند",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = VisGreen
                        )
                        Text(
                            "فقط نتیجه‌های کلی و نمایشی",
                            fontSize = 10.sp,
                            color = VisSoftText
                        )
                        ShopVisibilityOps.visibleToShop.forEach { metric ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = VisDeep,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(metric.title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                    Text(metric.displayCount, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = VisGold)
                                    Text(metric.note, fontSize = 10.sp, color = VisSoftText)
                                }
                            }
                        }
                    }
                }

                // Column 2: What the shop does NOT see
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = VisCard),
                    border = BorderStroke(1.dp, VisRed.copy(alpha = 0.55f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "مغازه نمی‌بیند",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = VisRed
                        )
                        Text(
                            "کاملاً محلی روی گوشی",
                            fontSize = 10.sp,
                            color = VisSoftText
                        )
                        ShopVisibilityOps.hiddenFromShop.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = VisDeep,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("✕ ${item.title}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = VisRed)
                                    Text(item.explanation, fontSize = 10.sp, color = VisSoftText)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Interactive consent-gate demo
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = VisCard),
                border = BorderStroke(1.dp, VisGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "نمونه رضایت مشتری تازه (نمایشی)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(shape = RoundedCornerShape(8.dp), color = VisGold.copy(alpha = 0.22f)) {
                            Text(
                                VISIBILITY_DEMO_LABEL,
                                color = VisGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        "مشتری تازه فقط وقتی به مغازه می‌رسد که خودش رضایت داده باشد.",
                        fontSize = 12.sp,
                        color = VisGold
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VisDeep,
                        border = BorderStroke(1.dp, if (consentSample.reachedShop) VisGreen else VisRed.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(consentSample.customerLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(
                                consentSample.statusText,
                                fontSize = 12.sp,
                                color = if (consentSample.reachedShop) VisGreen else VisRed
                            )
                        }
                    }
                    if (consentSample.userConsented) {
                        OutlinedButton(
                            onClick = { consentSample = ShopVisibilityOps.toggleConsent(consentSample) },
                            border = BorderStroke(1.dp, VisRed),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("آزمایش لغو رضایت (نمایشی)", color = VisRed)
                        }
                    } else {
                        Button(
                            onClick = { consentSample = ShopVisibilityOps.toggleConsent(consentSample) },
                            colors = ButtonDefaults.buttonColors(containerColor = VisGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("آزمایش دادن رضایت (نمایشی)", color = VisBg, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

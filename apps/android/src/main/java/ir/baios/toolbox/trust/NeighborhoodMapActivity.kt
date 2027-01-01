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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val MapBg = AuroraPalette.Ink
private val MapCard = AuroraPalette.ReadingPanel
private val MapDeep = AuroraPalette.Inset
private val MapGold = AuroraPalette.Lime
private val MapSoftText = AuroraPalette.Text
private val MapPark = Color(0xFF1C6B4D)
private val MapStreet = Color(0xFF285F4D)

class NeighborhoodMapActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                NeighborhoodMapScreen(
                    onBack = { finish() },
                    onOpenReceipts = {
                        startActivity(Intent(this, TrustReceiptsActivity::class.java))
                    }
                )
            }
        }
    }
}

@Composable
private fun NeighborhoodMapScreen(
    onBack: () -> Unit,
    onOpenReceipts: () -> Unit
) {
    var selectedZone by remember { mutableStateOf("همه") }
    val visiblePins = TrustReceiptMapOps.pinsForZone(selectedZone)
    var selectedPinId by remember { mutableStateOf(TrustDemoCatalog.mapPins.first().id) }
    val activePin = visiblePins.firstOrNull { it.id == selectedPinId } ?: visiblePins.first()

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
                        "نقشه زنده محله (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MapGold
                    )
                    Text(
                        "نمای ساده و مصنوعی محله؛ بدون نقشه واقعی و بدون مکان دقیق کاربر.",
                        fontSize = 12.sp,
                        color = MapSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = MapGold, fontSize = 15.sp)
                }
            }

            TrustDemoBanner(
                text = "نمایشی — مکان دقیق شما خوانده نمی‌شود و هیچ نقشه واقعی یا سروری در کار نیست. نقاط روی صفحه فقط مغازه‌های نمونه مصنوعی هستند."
            )

            Button(
                onClick = onOpenReceipts,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MapGold)
            ) {
                Text("باز کردن رسید اعتماد (نمایشی)", color = MapBg, fontWeight = FontWeight.SemiBold)
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TrustDemoCatalog.zones) { zone ->
                    FilterChip(
                        selected = selectedZone == zone,
                        onClick = { selectedZone = zone },
                        label = { Text(if (zone == "همه") "همه بخش‌ها" else "بخش $zone (نمایشی)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MapGold,
                            selectedLabelColor = MapBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            // Simple stylized neighborhood sketch — strictly synthetic, no GPS or real map tiles.
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MapDeep)
                    .border(1.dp, MapGold.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            ) {
                val mapW = maxWidth
                val mapH = maxHeight

                Canvas(Modifier.fillMaxSize()) {
                    // Stylized grid streets
                    drawLine(MapStreet, Offset(0f, size.height * 0.35f), Offset(size.width, size.height * 0.35f), strokeWidth = 10f)
                    drawLine(MapStreet, Offset(0f, size.height * 0.68f), Offset(size.width, size.height * 0.68f), strokeWidth = 10f)
                    drawLine(MapStreet, Offset(size.width * 0.38f, 0f), Offset(size.width * 0.38f, size.height), strokeWidth = 10f)
                    drawLine(MapStreet, Offset(size.width * 0.72f, 0f), Offset(size.width * 0.72f, size.height), strokeWidth = 8f)
                    // Stylized park block
                    drawRoundRect(
                        color = MapPark,
                        topLeft = Offset(size.width * 0.42f, size.height * 0.08f),
                        size = androidx.compose.ui.geometry.Size(size.width * 0.25f, size.height * 0.2f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(18f, 18f)
                    )
                    // Stylized neighborhood center circle (NOT user location)
                    drawCircle(
                        color = MapStreet.copy(alpha = 0.8f),
                        radius = 28f,
                        center = Offset(size.width * 0.5f, size.height * 0.5f)
                    )
                }

                Text(
                    "نمای ساده محله (نمایشی)",
                    fontSize = 11.sp,
                    color = MapSoftText.copy(alpha = 0.8f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                )

                visiblePins.forEach { pin ->
                    val isSelected = pin.id == activePin.id
                    val offsetX = (mapW - 36.dp) * pin.relativeX
                    val offsetY = (mapH - 36.dp) * pin.relativeY
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset(x = offsetX, y = offsetY)
                            .size(if (isSelected) 36.dp else 28.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) MapGold else MapCard)
                            .border(2.dp, if (isSelected) Color.White else MapGold, CircleShape)
                            .clickable { selectedPinId = pin.id }
                    ) {
                        Text(
                            pin.name.first().toString(),
                            color = if (isSelected) MapBg else MapGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MapCard),
                border = BorderStroke(1.dp, MapGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(activePin.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                        TrustDemoTag()
                    }
                    Text("${activePin.category} • بخش ${activePin.zone} (نمایشی)", fontSize = 12.sp, color = MapSoftText)
                    Text("فاصله تقریبی: ${activePin.distanceHint}", fontSize = 13.sp, color = MapGold)
                    Text("وضعیت: ${activePin.statusLabel}", fontSize = 12.sp, color = Color(0xFFE5FFA4))
                    Text("پیشنهاد: ${activePin.offerHint}", fontSize = 12.sp, color = Color(0xFFFFE082))
                }
            }

            Text(
                "مغازه‌های نمایشی این نمای ساده (${visiblePins.size} مورد)",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            visiblePins.forEach { pin ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (pin.id == activePin.id) MapCard else MapDeep,
                    border = BorderStroke(1.dp, if (pin.id == activePin.id) MapGold else Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedPinId = pin.id }
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(pin.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("${pin.distanceHint} • ${pin.statusLabel}", color = MapSoftText, fontSize = 11.sp)
                        }
                        TrustDemoTag()
                    }
                }
            }
        }
    }
}

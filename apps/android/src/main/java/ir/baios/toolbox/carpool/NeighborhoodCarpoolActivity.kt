package ir.baios.toolbox.carpool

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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

private val CpBg = AuroraPalette.Ink
private val CpCard = AuroraPalette.ReadingPanel
private val CpDeep = AuroraPalette.Inset
private val CpGold = AuroraPalette.Lime
private val CpSoftText = AuroraPalette.Text
private val CpWarn = Color(0xFFFFD180)
private val CpSaved = AuroraPalette.PaleLime

/**
 * Local demo screen for «همسفری محله».
 * Shows synthetic neighbor routes with general origin/destination, time, and capacity.
 * Zero exact addresses, zero phone numbers, and zero data sent outside the device.
 * Requesting or cancelling a carpool spot happens strictly on-device with touch confirmation.
 */
class NeighborhoodCarpoolActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                NeighborhoodCarpoolScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun NeighborhoodCarpoolScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var requestedIds by remember { mutableStateOf(LocalCarpoolStore.requestedIds(context)) }
    var selectedPeriod by remember { mutableStateOf(CARPOOL_FILTER_ALL) }
    var requestedOnly by remember { mutableStateOf(false) }
    var pendingRequest by remember { mutableStateOf<CarpoolRoute?>(null) }
    var pendingCancel by remember { mutableStateOf<CarpoolRoute?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val visibleRoutes = remember(selectedPeriod, requestedOnly, requestedIds) {
        CarpoolOps.filterRoutes(
            routes = CarpoolDemoCatalog.routes,
            selectedPeriod = selectedPeriod,
            requestedOnly = requestedOnly,
            requestedIds = requestedIds
        )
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
                        "همسفری محله (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = CpGold
                    )
                    Text(
                        "مسیرهای نمایشی با مبدأ و مقصد کلی، ساعت و ظرفیت.",
                        fontSize = 12.sp,
                        color = CpSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = CpGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CpGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, CpGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — همه مسیرها، ساعت‌ها و ظرفیت‌ها مصنوعی هستند و هیچ نشانی دقیق یا شماره تماسی نمایش داده نمی‌شود. درخواست همسفری فقط با تأیید لمسی و روی همین گوشی ذخیره می‌شود.",
                    color = CpGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CpDeep,
                    border = BorderStroke(1.dp, CpGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "req-filter") {
                    FilterChip(
                        selected = requestedOnly,
                        onClick = { requestedOnly = !requestedOnly },
                        label = {
                            Text(
                                "درخواست‌های من (${CarpoolOps.toPersianDigits(requestedIds.size.toString())})"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CpGold,
                            selectedLabelColor = CpBg,
                            labelColor = Color.White
                        )
                    )
                }
                items(CarpoolDemoCatalog.filterPeriods, key = { it }) { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { selectedPeriod = period },
                        label = { Text(period) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CpGold,
                            selectedLabelColor = CpBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            if (visibleRoutes.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CpCard,
                    border = BorderStroke(1.dp, CpGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (requestedOnly) {
                            "هنوز درخواست همسفری نمایشی روی گوشی ثبت نکرده‌اید."
                        } else {
                            "در این بازه زمانی مسیر نمایشی وجود ندارد."
                        },
                        color = CpSoftText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                visibleRoutes.forEach { route ->
                    CarpoolRouteCard(
                        route = route,
                        isRequested = route.id in requestedIds,
                        onRequestRide = { pendingRequest = route },
                        onCancelRequest = { pendingCancel = route }
                    )
                }
            }

            Text(
                "درخواست‌های همسفری ذخیره‌شده روی گوشی: ${CarpoolOps.toPersianDigits(requestedIds.size.toString())} مسیر نمایشی",
                fontSize = 13.sp,
                color = CpSoftText
            )
        }
    }

    pendingRequest?.let { route ->
        AlertDialog(
            onDismissRequest = { pendingRequest = null },
            title = { Text("تأیید لمسی درخواست همسفری (نمایشی)") },
            text = {
                Text(
                    "آیا درخواست همسفری برای «${route.title}» (${route.departureTime}) فقط روی همین گوشی ذخیره شود؟\n\n" +
                        "هیچ نشانی دقیق، شماره تماس یا داده‌ای به همسایه یا مغازه ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalCarpoolStore.requestRide(context, route.id)
                        requestedIds = LocalCarpoolStore.requestedIds(context)
                        feedback = "درخواست همسفری نمایشی برای «${route.title}» فقط روی گوشی ثبت شد."
                        pendingRequest = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CpGold)
                ) {
                    Text("تأیید و ثبت روی گوشی", color = CpBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRequest = null }) { Text("انصراف") }
            }
        )
    }

    pendingCancel?.let { route ->
        AlertDialog(
            onDismissRequest = { pendingCancel = null },
            title = { Text("تأیید لمسی لغو درخواست (نمایشی)") },
            text = {
                Text("آیا درخواست همسفری نمایشی «${route.title}» از روی همین گوشی لغو شود؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalCarpoolStore.cancelRequest(context, route.id)
                        requestedIds = LocalCarpoolStore.requestedIds(context)
                        feedback = "درخواست همسفری نمایشی «${route.title}» لغو شد."
                        pendingCancel = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                ) {
                    Text("تأیید و لغو", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCancel = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun CarpoolRouteCard(
    route: CarpoolRoute,
    isRequested: Boolean,
    onRequestRide: () -> Unit,
    onCancelRequest: () -> Unit
) {
    val capacityText = CarpoolOps.remainingSeatsLabel(route, isRequested)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CpCard),
        border = BorderStroke(1.5.dp, CpGold.copy(alpha = if (isRequested) 0.9f else 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        route.periodLabel,
                        fontSize = 11.sp,
                        color = CpGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        route.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CpGold.copy(alpha = 0.22f)
                ) {
                    Text(
                        CARPOOL_DEMO_LABEL,
                        color = CpGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CpDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("مبدأ کلی: ${route.originGeneral}", color = CpSoftText, fontSize = 12.sp)
                    Text("مقصد کلی: ${route.destinationGeneral}", color = CpSoftText, fontSize = 12.sp)
                    Text("ساعت حرکت: ${route.departureTime}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "ظرفیت: $capacityText",
                        color = if (route.isFull && !isRequested) CpWarn else CpGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(route.note, color = CpSoftText, fontSize = 11.sp)

            when {
                isRequested -> {
                    Text(
                        "درخواست همسفری فقط روی همین گوشی ثبت شده است (بدون ارسال داده).",
                        fontSize = 12.sp,
                        color = CpSaved,
                        fontWeight = FontWeight.Medium
                    )
                    OutlinedButton(
                        onClick = onCancelRequest,
                        border = BorderStroke(1.dp, Color(0xFFE57373)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("لغو درخواست نمایشی روی گوشی", color = Color(0xFFFFB4B4))
                    }
                }
                route.isFull -> {
                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("تکمیل ظرفیت (نمایشی)", color = CpWarn)
                    }
                }
                else -> {
                    Button(
                        onClick = onRequestRide,
                        colors = ButtonDefaults.buttonColors(containerColor = CpGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("درخواست همسفری روی گوشی", color = CpBg, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

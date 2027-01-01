package ir.baios.toolbox.services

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

private val SrvBg = AuroraPalette.Ink
private val SrvCard = AuroraPalette.ReadingPanel
private val SrvDeep = AuroraPalette.Inset
private val SrvGold = AuroraPalette.Lime
private val SrvSoftText = AuroraPalette.Text
private val SrvWarn = Color(0xFFFFD180)
private val SrvSaved = AuroraPalette.PaleLime

/**
 * Local demo screen for «خدمت همسایه».
 * All services, prices, and conditions are synthetic demos with explicit «نمایشی» badges.
 * Zero real calls, zero payments, and zero data sent to any neighbor or shop.
 * Service requests and favorites are stored strictly on-device after touch confirmation.
 */
class NeighborServiceActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                NeighborServiceScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun NeighborServiceScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var requestedIds by remember { mutableStateOf(LocalNeighborServiceStore.requestedIds(context)) }
    var favoriteIds by remember { mutableStateOf(LocalNeighborServiceStore.favoriteIds(context)) }
    var selectedCategory by remember { mutableStateOf(SERVICE_FILTER_ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }

    var pendingRequest by remember { mutableStateOf<NeighborService?>(null) }
    var pendingCancelReq by remember { mutableStateOf<NeighborService?>(null) }
    var pendingFavSave by remember { mutableStateOf<NeighborService?>(null) }
    var pendingFavRemove by remember { mutableStateOf<NeighborService?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val visibleServices = remember(selectedCategory, favoritesOnly, favoriteIds) {
        NeighborServiceOps.filterServices(
            services = NeighborServiceDemoCatalog.services,
            selectedCategory = selectedCategory,
            favoritesOnly = favoritesOnly,
            favoriteIds = favoriteIds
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
                        "خدمت همسایه (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = SrvGold
                    )
                    Text(
                        "خدمت‌های نمایشی محله مثل تعمیر، نظافت، تدریس و جابه‌جایی.",
                        fontSize = 12.sp,
                        color = SrvSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = SrvGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SrvGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, SrvGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — همه خدمت‌ها، قیمت‌ها و شرایط مصنوعی هستند. بدون تماس یا پرداخت واقعی؛ درخواست خدمت و علاقه‌مندی فقط با تأیید لمسی و روی همین گوشی ذخیره می‌شود.",
                    color = SrvGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SrvDeep,
                    border = BorderStroke(1.dp, SrvGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "fav-filter") {
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        label = {
                            Text(
                                "علاقه‌مندی‌ها (${NeighborServiceOps.toPersianDigits(favoriteIds.size.toString())})"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SrvGold,
                            selectedLabelColor = SrvBg,
                            labelColor = Color.White
                        )
                    )
                }
                items(NeighborServiceDemoCatalog.filterCategories, key = { it }) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SrvGold,
                            selectedLabelColor = SrvBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            if (visibleServices.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SrvCard,
                    border = BorderStroke(1.dp, SrvGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (favoritesOnly) {
                            "هنوز خدمتی را در علاقه‌مندی‌های روی گوشی ذخیره نکرده‌اید."
                        } else {
                            "در این دسته خدمت نمایشی وجود ندارد."
                        },
                        color = SrvSoftText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                visibleServices.forEach { service ->
                    ServiceCard(
                        service = service,
                        isRequested = service.id in requestedIds,
                        isFavorite = service.id in favoriteIds,
                        onRequestService = { pendingRequest = service },
                        onCancelRequest = { pendingCancelReq = service },
                        onSaveFavorite = { pendingFavSave = service },
                        onRemoveFavorite = { pendingFavRemove = service }
                    )
                }
            }

            Text(
                "درخواست‌های نمایشی: ${NeighborServiceOps.toPersianDigits(requestedIds.size.toString())} • " +
                    "علاقه‌مندی‌ها: ${NeighborServiceOps.toPersianDigits(favoriteIds.size.toString())} (فقط روی گوشی)",
                fontSize = 13.sp,
                color = SrvSoftText
            )
        }
    }

    pendingRequest?.let { service ->
        AlertDialog(
            onDismissRequest = { pendingRequest = null },
            title = { Text("تأیید لمسی درخواست خدمت (نمایشی)") },
            text = {
                Text(
                    "آیا درخواست نمایشی «${service.title}» فقط روی همین گوشی ثبت شود؟\n\n" +
                        "هیچ تماس، پرداخت یا ارسال داده‌ای به همسایه یا مغازه انجام نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborServiceStore.requestService(context, service.id)
                        requestedIds = LocalNeighborServiceStore.requestedIds(context)
                        feedback = "درخواست نمایشی «${service.title}» با تأیید لمسی فقط روی گوشی ثبت شد."
                        pendingRequest = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SrvGold)
                ) {
                    Text("تأیید و ثبت روی گوشی", color = SrvBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRequest = null }) { Text("انصراف") }
            }
        )
    }

    pendingCancelReq?.let { service ->
        AlertDialog(
            onDismissRequest = { pendingCancelReq = null },
            title = { Text("تأیید لمسی لغو درخواست (نمایشی)") },
            text = {
                Text("آیا درخواست نمایشی «${service.title}» از روی همین گوشی لغو شود؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborServiceStore.cancelRequest(context, service.id)
                        requestedIds = LocalNeighborServiceStore.requestedIds(context)
                        feedback = "درخواست نمایشی «${service.title}» لغو شد."
                        pendingCancelReq = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                ) {
                    Text("تأیید و لغو", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCancelReq = null }) { Text("انصراف") }
            }
        )
    }

    pendingFavSave?.let { service ->
        AlertDialog(
            onDismissRequest = { pendingFavSave = null },
            title = { Text("تأیید لمسی ذخیره علاقه‌مندی (نمایشی)") },
            text = {
                Text(
                    "آیا «${service.title}» فقط روی همین گوشی در علاقه‌مندی‌ها ذخیره شود؟\n\n" +
                        "هیچ داده‌ای به همسایه یا مغازه ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborServiceStore.addFavorite(context, service.id)
                        favoriteIds = LocalNeighborServiceStore.favoriteIds(context)
                        feedback = "«${service.title}» با تأیید لمسی در علاقه‌مندی‌های روی گوشی ذخیره شد (نمایشی)."
                        pendingFavSave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SrvGold)
                ) {
                    Text("تأیید و ذخیره روی گوشی", color = SrvBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingFavSave = null }) { Text("انصراف") }
            }
        )
    }

    pendingFavRemove?.let { service ->
        AlertDialog(
            onDismissRequest = { pendingFavRemove = null },
            title = { Text("تأیید لمسی حذف علاقه‌مندی (نمایشی)") },
            text = {
                Text("آیا «${service.title}» از علاقه‌مندی‌های روی همین گوشی حذف شود؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborServiceStore.removeFavorite(context, service.id)
                        favoriteIds = LocalNeighborServiceStore.favoriteIds(context)
                        feedback = "«${service.title}» از علاقه‌مندی‌های روی گوشی حذف شد."
                        pendingFavRemove = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                ) {
                    Text("تأیید و حذف", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingFavRemove = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun ServiceCard(
    service: NeighborService,
    isRequested: Boolean,
    isFavorite: Boolean,
    onRequestService: () -> Unit,
    onCancelRequest: () -> Unit,
    onSaveFavorite: () -> Unit,
    onRemoveFavorite: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SrvCard),
        border = BorderStroke(1.5.dp, SrvGold.copy(alpha = if (isRequested || isFavorite) 0.9f else 0.4f)),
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
                        service.category,
                        fontSize = 11.sp,
                        color = SrvGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        service.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SrvGold.copy(alpha = 0.22f)
                ) {
                    Text(
                        SERVICE_DEMO_LABEL,
                        color = SrvGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SrvDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "قیمت نمایشی: ${service.priceLabel}",
                        color = SrvGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "ارائه‌دهنده: ${service.providerLabel}",
                        color = SrvSoftText,
                        fontSize = 12.sp
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SrvDeep,
                border = BorderStroke(1.dp, SrvGold.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("شرایط روشن:", color = SrvWarn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(service.conditions, color = SrvSoftText, fontSize = 12.sp)
                }
            }

            if (isRequested) {
                Text(
                    "درخواست نمایشی فقط روی گوشی ثبت شده است (بدون تماس یا پرداخت).",
                    fontSize = 12.sp,
                    color = SrvSaved,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isRequested) {
                    OutlinedButton(
                        onClick = onCancelRequest,
                        border = BorderStroke(1.dp, Color(0xFFE57373)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("لغو درخواست", color = Color(0xFFFFB4B4), fontSize = 12.sp)
                    }
                } else {
                    Button(
                        onClick = onRequestService,
                        colors = ButtonDefaults.buttonColors(containerColor = SrvGold),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("درخواست نمایشی", color = SrvBg, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }

                if (isFavorite) {
                    OutlinedButton(
                        onClick = onRemoveFavorite,
                        border = BorderStroke(1.dp, SrvSaved.copy(alpha = 0.8f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("حذف علاقه‌مندی", color = SrvSaved, fontSize = 12.sp)
                    }
                } else {
                    OutlinedButton(
                        onClick = onSaveFavorite,
                        border = BorderStroke(1.dp, SrvGold.copy(alpha = 0.7f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("علاقه‌مندی", color = SrvGold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

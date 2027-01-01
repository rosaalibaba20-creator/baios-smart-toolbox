package ir.baios.toolbox.market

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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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

private val MktBg = AuroraPalette.Ink
private val MktCard = AuroraPalette.ReadingPanel
private val MktDeep = AuroraPalette.Inset
private val MktGold = AuroraPalette.Lime
private val MktSoftText = AuroraPalette.Text
private val MktWarn = Color(0xFFFFD180)
private val MktSaved = AuroraPalette.PaleLime

private data class PendingListingDraft(
    val title: String,
    val category: String,
    val priceRaw: String,
    val conditions: String
)

/**
 * Local demo screen for «بازارچه همسایه‌ها».
 * All listings are synthetic demos with explicit «نمایشی» badges.
 * Zero real calls, zero payments, and zero data sent to any shop or neighbor.
 * Creating a listing or saving/removing a favorite requires touch confirmation
 * and stays strictly on this device.
 */
class NeighborMarketActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                NeighborMarketScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun NeighborMarketScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var allListings by remember { mutableStateOf(LocalNeighborMarketStore.listings(context)) }
    var favoriteIds by remember { mutableStateOf(LocalNeighborMarketStore.favoriteIds(context)) }
    var selectedCategory by remember { mutableStateOf(MARKET_FILTER_ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }

    var showCreateForm by remember { mutableStateOf(false) }
    var titleInput by remember { mutableStateOf("") }
    var formCategory by remember { mutableStateOf(NeighborMarketDemoCatalog.categories.first()) }
    var priceInput by remember { mutableStateOf("") }
    var conditionsInput by remember { mutableStateOf("") }

    var pendingCreate by remember { mutableStateOf<PendingListingDraft?>(null) }
    var pendingFavSave by remember { mutableStateOf<NeighborListing?>(null) }
    var pendingFavRemove by remember { mutableStateOf<NeighborListing?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val visibleListings = remember(allListings, selectedCategory, favoritesOnly, favoriteIds) {
        NeighborMarketOps.filterListings(
            listings = allListings,
            selectedCategory = selectedCategory,
            favoritesOnly = favoritesOnly,
            favoriteIds = favoriteIds
        )
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = MktGold,
        unfocusedBorderColor = MktSoftText.copy(alpha = 0.6f),
        focusedLabelColor = MktGold,
        unfocusedLabelColor = MktSoftText
    )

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
                        "بازارچه همسایه‌ها (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MktGold
                    )
                    Text(
                        "آگهی‌های نمایشی محله بدون تماس یا پرداخت واقعی، فقط روی گوشی.",
                        fontSize = 12.sp,
                        color = MktSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = MktGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MktGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, MktGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — همه آگهی‌ها، قیمت‌ها و شرایط مصنوعی هستند. بدون تماس یا پرداخت واقعی؛ ثبت آگهی و علاقه‌مندی فقط با تأیید لمسی و روی همین گوشی ذخیره می‌شود.",
                    color = MktGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MktDeep,
                    border = BorderStroke(1.dp, MktGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            if (showCreateForm) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MktCard),
                    border = BorderStroke(1.dp, MktGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "ثبت آگهی نمایشی جدید (فقط روی گوشی)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MktGold
                        )
                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = { titleInput = it },
                            label = { Text("عنوان آگهی نمایشی") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("دسته‌بندی:", fontSize = 12.sp, color = MktSoftText)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(NeighborMarketDemoCatalog.categories, key = { it }) { cat ->
                                FilterChip(
                                    selected = formCategory == cat,
                                    onClick = { formCategory = cat },
                                    label = { Text(cat) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MktGold,
                                        selectedLabelColor = MktBg,
                                        labelColor = Color.White
                                    )
                                )
                            }
                        }
                        OutlinedTextField(
                            value = priceInput,
                            onValueChange = { priceInput = it },
                            label = { Text("قیمت نمایشی به تومان (یا خالی برای رایگان)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = conditionsInput,
                            onValueChange = { conditionsInput = it },
                            label = { Text("شرایط روشن آگهی (اختیاری)") },
                            singleLine = false,
                            maxLines = 2,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (titleInput.trim().isEmpty()) {
                                        feedback = "لطفاً عنوان آگهی نمایشی را وارد کنید."
                                    } else {
                                        pendingCreate = PendingListingDraft(
                                            title = titleInput.trim(),
                                            category = formCategory,
                                            priceRaw = priceInput.trim(),
                                            conditions = conditionsInput.trim()
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MktGold),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("ثبت نمایشی", color = MktBg, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = {
                                    showCreateForm = false
                                    titleInput = ""
                                    priceInput = ""
                                    conditionsInput = ""
                                },
                                border = BorderStroke(1.dp, MktSoftText.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("بستن", color = MktSoftText)
                            }
                        }
                    }
                }
            } else {
                Button(
                    onClick = { showCreateForm = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MktGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "ثبت آگهی نمایشی جدید روی گوشی",
                        color = MktBg,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "fav-filter") {
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        label = {
                            Text(
                                "علاقه‌مندی‌ها (${NeighborMarketOps.toPersianDigits(favoriteIds.size.toString())})"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MktGold,
                            selectedLabelColor = MktBg,
                            labelColor = Color.White
                        )
                    )
                }
                items(NeighborMarketDemoCatalog.filterCategories, key = { it }) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MktGold,
                            selectedLabelColor = MktBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            if (visibleListings.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MktCard,
                    border = BorderStroke(1.dp, MktGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (favoritesOnly) {
                            "هنوز آگهی نمایشی در علاقه‌مندی‌های روی گوشی ذخیره نکرده‌اید."
                        } else {
                            "در این دسته آگهی نمایشی وجود ندارد."
                        },
                        color = MktSoftText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                visibleListings.forEach { listing ->
                    val isFav = listing.id in favoriteIds
                    ListingCard(
                        listing = listing,
                        isFavorite = isFav,
                        onRequestFavSave = { pendingFavSave = listing },
                        onRequestFavRemove = { pendingFavRemove = listing }
                    )
                }
            }

            Text(
                "علاقه‌مندی‌های ذخیره‌شده روی گوشی: ${NeighborMarketOps.toPersianDigits(favoriteIds.size.toString())} آگهی نمایشی",
                fontSize = 13.sp,
                color = MktSoftText
            )
        }
    }

    pendingCreate?.let { draft ->
        val previewPrice = NeighborMarketOps.formatDemoPrice(draft.priceRaw)
        AlertDialog(
            onDismissRequest = { pendingCreate = null },
            title = { Text("تأیید لمسی ثبت آگهی (نمایشی)") },
            text = {
                Text(
                    "آیا آگهی نمایشی «${draft.title}» در دسته «${draft.category}» با قیمت «$previewPrice» فقط روی همین گوشی ثبت شود؟\n\n" +
                        "هیچ تماس یا پرداخت واقعی انجام نمی‌شود و داده‌ای ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val created = LocalNeighborMarketStore.createListing(
                            context = context,
                            title = draft.title,
                            category = draft.category,
                            rawPrice = draft.priceRaw,
                            conditions = draft.conditions
                        )
                        allListings = LocalNeighborMarketStore.listings(context)
                        if (created != null) {
                            feedback = "آگهی نمایشی «${created.title}» با تأیید لمسی فقط روی گوشی ثبت شد."
                            selectedCategory = MARKET_FILTER_ALL
                            favoritesOnly = false
                            titleInput = ""
                            priceInput = ""
                            conditionsInput = ""
                            showCreateForm = false
                        }
                        pendingCreate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MktGold)
                ) {
                    Text("تأیید و ثبت روی گوشی", color = MktBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCreate = null }) { Text("انصراف") }
            }
        )
    }

    pendingFavSave?.let { listing ->
        AlertDialog(
            onDismissRequest = { pendingFavSave = null },
            title = { Text("تأیید لمسی ذخیره علاقه‌مندی (نمایشی)") },
            text = {
                Text(
                    "آیا آگهی نمایشی «${listing.title}» فقط روی همین گوشی در فهرست علاقه‌مندی‌ها ذخیره شود؟\n\n" +
                        "بدون تماس، پرداخت یا ارسال داده به مغازه یا همسایه."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborMarketStore.addFavorite(context, listing.id)
                        favoriteIds = LocalNeighborMarketStore.favoriteIds(context)
                        feedback = "«${listing.title}» با تأیید لمسی در علاقه‌مندی‌های روی گوشی ذخیره شد (نمایشی)."
                        pendingFavSave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MktGold)
                ) {
                    Text("تأیید و ذخیره روی گوشی", color = MktBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingFavSave = null }) { Text("انصراف") }
            }
        )
    }

    pendingFavRemove?.let { listing ->
        AlertDialog(
            onDismissRequest = { pendingFavRemove = null },
            title = { Text("تأیید لمسی حذف علاقه‌مندی (نمایشی)") },
            text = {
                Text("آیا «${listing.title}» از علاقه‌مندی‌های روی همین گوشی حذف شود؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborMarketStore.removeFavorite(context, listing.id)
                        favoriteIds = LocalNeighborMarketStore.favoriteIds(context)
                        feedback = "«${listing.title}» از علاقه‌مندی‌های روی گوشی حذف شد."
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
private fun ListingCard(
    listing: NeighborListing,
    isFavorite: Boolean,
    onRequestFavSave: () -> Unit,
    onRequestFavRemove: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MktCard),
        border = BorderStroke(1.5.dp, MktGold.copy(alpha = if (isFavorite) 0.9f else 0.4f)),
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
                        listing.category,
                        fontSize = 11.sp,
                        color = MktGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        listing.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MktGold.copy(alpha = 0.22f)
                ) {
                    Text(
                        MARKET_DEMO_LABEL,
                        color = MktGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MktDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "قیمت نمایشی: ${listing.priceLabel}",
                        color = MktGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "ثبت‌کننده: ${listing.sellerLabel}",
                        color = MktSoftText,
                        fontSize = 12.sp
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MktDeep,
                border = BorderStroke(1.dp, MktGold.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("شرایط روشن:", color = MktWarn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(listing.conditions, color = MktSoftText, fontSize = 12.sp)
                }
            }

            if (isFavorite) {
                Text(
                    "در علاقه‌مندی‌های محلی این گوشی ذخیره شده است (بدون تماس یا ارسال داده).",
                    fontSize = 12.sp,
                    color = MktSaved,
                    fontWeight = FontWeight.Medium
                )
                OutlinedButton(
                    onClick = onRequestFavRemove,
                    border = BorderStroke(1.dp, Color(0xFFE57373)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("حذف از علاقه‌مندی (نمایشی)", color = Color(0xFFFFB4B4))
                }
            } else {
                Button(
                    onClick = onRequestFavSave,
                    colors = ButtonDefaults.buttonColors(containerColor = MktGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ذخیره علاقه‌مندی روی گوشی", color = MktBg, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

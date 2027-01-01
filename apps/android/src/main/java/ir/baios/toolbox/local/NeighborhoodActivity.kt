package ir.baios.toolbox.local

import ir.baios.toolbox.ui.AuroraPalette
import ir.baios.toolbox.ui.AuroraArt
import ir.baios.toolbox.ui.AuroraIllustration
import ir.baios.toolbox.ui.auroraGlass
import androidx.compose.foundation.layout.size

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

private val EmeraldBg = AuroraPalette.Ink
private val EmeraldCard = AuroraPalette.ReadingPanel
private val EmeraldDeep = AuroraPalette.Inset
private val GoldAccent = AuroraPalette.Lime
private val SoftText = AuroraPalette.Text

class NeighborhoodActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                NeighborhoodScreen(
                    context = this,
                    onBack = { finish() },
                    onOpenWallet = {
                        startActivity(Intent(this, WalletActivity::class.java))
                    },
                    onOpenKitchen = {
                        startActivity(Intent(this, ir.baios.toolbox.kitchen.NeighborhoodKitchenActivity::class.java))
                    },
                    onOpenCare = {
                        startActivity(Intent(this, ir.baios.toolbox.care.NeighborhoodCareActivity::class.java))
                    },
                    onOpenRepair = {
                        startActivity(Intent(this, ir.baios.toolbox.repair.NeighborhoodRepairActivity::class.java))
                    },
                    onOpenFlowers = {
                        startActivity(Intent(this, ir.baios.toolbox.flowers.NeighborhoodFlowersActivity::class.java))
                    },
                    onOpenGatherings = {
                        startActivity(Intent(this, ir.baios.toolbox.gatherings.NeighborhoodGatheringsActivity::class.java))
                    },
                    onOpenDailyShopping = {
                        startActivity(Intent(this, ir.baios.toolbox.dailyshopping.NeighborhoodDailyShoppingActivity::class.java))
                    },
                    onOpenAlerts = {
                        startActivity(Intent(this, ir.baios.toolbox.alerts.NeighborhoodAlertsActivity::class.java))
                    },
                    onOpenPets = {
                        startActivity(Intent(this, ir.baios.toolbox.pets.NeighborhoodPetsActivity::class.java))
                    },
                    onOpenCafe = {
                        startActivity(Intent(this, ir.baios.toolbox.cafe.CafeMenuActivity::class.java))
                    },
                    onOpenGroupBuy = {
                        startActivity(Intent(this, ir.baios.toolbox.deals.GroupBuyActivity::class.java))
                    },
                    onOpenNeeds = {
                        startActivity(Intent(this, ir.baios.toolbox.deals.NeedsActivity::class.java))
                    },
                    onOpenReviews = {
                        startActivity(Intent(this, ir.baios.toolbox.reviews.ShopReviewsActivity::class.java))
                    },
                    onOpenBusinessSearch = {
                        startActivity(Intent(this, ir.baios.toolbox.businesssearch.LocalBusinessSearchActivity::class.java))
                    }
                )
            }
        }
    }
}

@Composable
private fun NeighborhoodScreen(
    context: android.content.Context,
    onBack: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenKitchen: () -> Unit,
    onOpenCare: () -> Unit,
    onOpenRepair: () -> Unit,
    onOpenFlowers: () -> Unit,
    onOpenGatherings: () -> Unit,
    onOpenDailyShopping: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenPets: () -> Unit,
    onOpenCafe: () -> Unit,
    onOpenGroupBuy: () -> Unit,
    onOpenNeeds: () -> Unit,
    onOpenReviews: () -> Unit,
    onOpenBusinessSearch: () -> Unit
) {
    var selectedNeighborhoodId by remember {
        mutableStateOf(LocalWalletStore.selectedNeighborhoodId(context))
    }
    var savedIds by remember { mutableStateOf(LocalWalletStore.savedOfferIds(context)) }
    var followedIds by remember { mutableStateOf(LocalWalletStore.followedShopIds(context)) }
    var pendingSave by remember { mutableStateOf<DemoOffer?>(null) }
    var pendingDelete by remember { mutableStateOf<DemoOffer?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val nearbyShops = DemoCatalog.shopsInNeighborhood(selectedNeighborhoodId)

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
                        "محله من (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldAccent
                    )
                    Text(
                        "انتخاب محله، مغازه‌های نزدیک، ستاره و نظرها همگی نمایشی هستند.",
                        fontSize = 12.sp,
                        color = SoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = GoldAccent, fontSize = 15.sp)
                }
            }

            DemoBadgeBanner(
                text = "نمایشی — همه نام‌ها، فاصله‌ها، ستاره‌ها و نظرها نمونه و مصنوعی هستند و هیچ موقعیت مکانی واقعی یا اطلاعات خصوصی خوانده نمی‌شود."
            )

            feedback?.let { message ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldDeep,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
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

            Text("انتخاب محله (نمایشی):", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DemoCatalog.neighborhoods, key = { it.id }) { neighborhood ->
                    val selected = neighborhood.id == selectedNeighborhoodId
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedNeighborhoodId = neighborhood.id
                            LocalWalletStore.setNeighborhoodId(context, neighborhood.id)
                            feedback = "محله نمونه انتخاب شد: ${neighborhood.name}"
                        },
                        label = { Text(neighborhood.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldAccent,
                            selectedLabelColor = EmeraldBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            Button(
                onClick = onOpenWallet,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
            ) {
                Text("باز کردن کیف عضویت (${savedIds.size} پیشنهاد ذخیره‌شده)", color = EmeraldBg, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onOpenBusinessSearch,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Text("جست‌وجوی کسب‌وکار محلی (همدان — بوعلی و مهدیه تأییدنشده)", color = GoldAccent, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onOpenKitchen,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Text("آشپزخانه همسایه (نمایشی)", color = GoldAccent, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onOpenCare,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Text("نگهداری کودک و سالمند محله (نمایشی)", color = GoldAccent, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onOpenRepair,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Text("تعمیرکار محله (نمایشی)", color = GoldAccent, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onOpenFlowers,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Text("باغ و گل محله (نمایشی)", color = GoldAccent, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onOpenGatherings,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Text("جلسه و دورهمی محله (نمایشی)", color = GoldAccent, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onOpenDailyShopping,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Text("خرید روزانه محله (نمایشی)", color = GoldAccent, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onOpenAlerts,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Text("امنیت و هشدار محله (نمایشی)", color = GoldAccent, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onOpenPets,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Text("حیوان خانگی محله (نمایشی)", color = GoldAccent, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onOpenGroupBuy,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Text("خرید گروهی و اعلام نیاز (نمایشی)", color = GoldAccent, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onOpenNeeds,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Text("اعلام نیاز محلی (نمایشی)", color = GoldAccent, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onOpenReviews,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Text("امتیاز و نظر مغازه (نمایشی)", color = GoldAccent, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onOpenCafe,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, GoldAccent)
            ) {
                Text("منوی سه‌بعدی کافه (نمایشی)", color = GoldAccent, fontWeight = FontWeight.SemiBold)
            }

            Text(
                "مغازه‌های نزدیک نمایشی (${nearbyShops.size} مورد)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            nearbyShops.forEach { shop ->
                val isFollowed = shop.id in followedIds
                val shopOffers = DemoCatalog.offersForShop(shop.id)
                NearbyShopCard(
                    shop = shop,
                    isFollowed = isFollowed,
                    onToggleFollow = {
                        followedIds = LocalWalletStore.toggleFollowShop(context, shop.id)
                        feedback = if (shop.id in followedIds) {
                            "«${shop.name}» به کارت‌های نمایشی کیف عضویت اضافه شد."
                        } else {
                            "دنبال کردن نمایشی «${shop.name}» متوقف شد."
                        }
                    },
                    offers = shopOffers,
                    savedIds = savedIds,
                    onSaveOffer = { pendingSave = it },
                    onRemoveOffer = { pendingDelete = it }
                )
            }
        }
    }

    pendingSave?.let { offer ->
        AlertDialog(
            onDismissRequest = { pendingSave = null },
            title = { Text("تأیید لمسی ذخیره پیشنهاد (نمایشی)") },
            text = {
                Text("آیا «${offer.title}» (پایان: ${offer.expiresAt}) فقط روی همین گوشی در کیف عضویت ذخیره شود؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val added = LocalWalletStore.saveOffer(context, offer.id)
                        savedIds = LocalWalletStore.savedOfferIds(context)
                        feedback = if (added) {
                            "پیشنهاد نمایشی ذخیره شد: ${offer.title}"
                        } else {
                            "این پیشنهاد قبلاً ذخیره شده است."
                        }
                        pendingSave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                ) {
                    Text("تأیید و ذخیره", color = EmeraldBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSave = null }) {
                    Text("انصراف")
                }
            }
        )
    }

    pendingDelete?.let { offer ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("تأیید لمسی حذف پیشنهاد (نمایشی)") },
            text = {
                Text("آیا «${offer.title}» از کیف عضویت همین گوشی حذف شود؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalWalletStore.removeOffer(context, offer.id)
                        savedIds = LocalWalletStore.savedOfferIds(context)
                        feedback = "پیشنهاد نمایشی حذف شد: ${offer.title}"
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                ) {
                    Text("تأیید و حذف", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
private fun NearbyShopCard(
    shop: DemoShop,
    isFollowed: Boolean,
    onToggleFollow: () -> Unit,
    offers: List<DemoOffer>,
    savedIds: List<String>,
    onSaveOffer: (DemoOffer) -> Unit,
    onRemoveOffer: (DemoOffer) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier.fillMaxWidth().auroraGlass(22, .76f)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(shop.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("${shop.category} • ${shop.distanceLabel}", fontSize = 12.sp, color = SoftText)
                }
                AuroraIllustration(
                    if (shop.name.contains("نان") || shop.category.contains("نان")) AuroraArt.BAKERY else AuroraArt.GROCERY,
                    Modifier.size(76.dp)
                )
                Surface(shape = RoundedCornerShape(8.dp), color = GoldAccent.copy(alpha = 0.22f)) {
                    Text(
                        DEMO_LABEL,
                        color = GoldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                "امتیاز نمایشی: ★ ${shop.rating} (${shop.reviewCount} نظر نمونه)",
                fontSize = 13.sp,
                color = GoldAccent,
                fontWeight = FontWeight.Medium
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = EmeraldDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("نظرهای نمونه (نمایشی):", fontSize = 12.sp, color = GoldAccent, fontWeight = FontWeight.Bold)
                    shop.sampleReviews.forEach { review ->
                        Text(
                            "★${review.stars} ${review.author}: ${review.comment}",
                            fontSize = 12.sp,
                            color = SoftText
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onToggleFollow,
                border = BorderStroke(1.dp, GoldAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (isFollowed) "در حال دنبال کردن (نمایشی) — لغو" else "دنبال کردن در کیف عضویت (نمایشی)",
                    color = GoldAccent
                )
            }

            offers.forEach { offer ->
                val isSaved = offer.id in savedIds
                OfferCard(
                    offer = offer,
                    actionLabel = if (isSaved) "حذف از کیف" else "ذخیره در کیف",
                    isDestructive = isSaved,
                    onAction = { if (isSaved) onRemoveOffer(offer) else onSaveOffer(offer) }
                )
            }
        }
    }
}

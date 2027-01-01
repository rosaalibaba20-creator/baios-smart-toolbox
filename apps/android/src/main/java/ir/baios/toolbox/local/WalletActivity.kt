package ir.baios.toolbox.local

import ir.baios.toolbox.ui.AuroraPalette

import ir.baios.toolbox.nava.GlassScreen

import android.content.Intent
import android.os.Bundle
import ir.baios.toolbox.club.ClubMembership
import ir.baios.toolbox.club.ClubOffer
import ir.baios.toolbox.club.CustomerClubActivity
import ir.baios.toolbox.club.LocalCustomerClubStore
import ir.baios.toolbox.rooms.AppRoom
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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

private val EmeraldBg = AuroraPalette.Ink
private val EmeraldCard = AuroraPalette.ReadingPanel
private val EmeraldDeep = AuroraPalette.Inset
private val GoldAccent = AuroraPalette.Lime
private val SoftText = AuroraPalette.Text

class WalletActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                WalletScreen(
                    context = this,
                    onBack = { finish() },
                    onOpenNeighborhood = {
                        startActivity(Intent(this, NeighborhoodActivity::class.java))
                    },
                    onOpenClub = {
                        startActivity(
                            Intent(this, CustomerClubActivity::class.java)
                                .putExtra(CustomerClubActivity.EXTRA_ROOM_ID, AppRoom.LIFE.id)
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun WalletScreen(
    context: android.content.Context,
    onBack: () -> Unit,
    onOpenNeighborhood: () -> Unit,
    onOpenClub: () -> Unit
) {
    var savedIds by remember { mutableStateOf(LocalWalletStore.savedOfferIds(context)) }
    var followedIds by remember { mutableStateOf(LocalWalletStore.followedShopIds(context)) }
    var lifeMembers by remember { mutableStateOf(LocalCustomerClubStore.loadMembers(context, AppRoom.LIFE)) }
    var lifeOffers by remember { mutableStateOf(LocalCustomerClubStore.loadOffers(context, AppRoom.LIFE)) }
    var pendingDelete by remember { mutableStateOf<DemoOffer?>(null) }
    var pendingSave by remember { mutableStateOf<DemoOffer?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val lifeSummary = remember(lifeMembers, lifeOffers) {
        WalletMembershipOps.summarizeLifeRoom(lifeMembers, lifeOffers)
    }
    val followedShops = WalletStateOps.followedShopsFromIds(followedIds)
    val savedOffers = WalletStateOps.savedOffersFromIds(savedIds)
    val moreDemoOffers = DemoCatalog.offers.filter { it.id !in savedIds }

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
                        "کیف پول و عضویت (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldAccent
                    )
                    Text(
                        "عضویت‌ها، امتیاز و پیشنهادهای نمایشی اتاق زندگی؛ همه فقط روی گوشی ذخیره می‌شوند.",
                        fontSize = 12.sp,
                        color = SoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = GoldAccent, fontSize = 15.sp)
                }
            }

            DemoBadgeBanner(
                text = "نمایشی — بدون پرداخت، کارت بانکی، عضویت واقعی، پیام، تماس، اتصال به مغازه یا ارسال به سرور. داده شخصی (اتاق زندگی) و کسب‌وکار کاملاً جدا نگهداری می‌شوند."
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

            // Life-room demo summary card.
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = EmeraldCard),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "خلاصه اتاق زندگی",
                            color = GoldAccent,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            WalletMembershipOps.DEMO_BADGE_FA,
                            color = GoldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "عضویت‌ها: ${WalletMembershipOps.numberFa(lifeSummary.membershipCount)}",
                            color = SoftText,
                            fontSize = 13.sp
                        )
                        Text(
                            "امتیاز کل: ${WalletMembershipOps.numberFa(lifeSummary.totalPoints)}",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "پیشنهادها: ${WalletMembershipOps.numberFa(lifeSummary.offerCount)}",
                            color = SoftText,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenNeighborhood,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent)
                ) {
                    Text("محله من (نمایشی)", color = EmeraldBg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = onOpenClub,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, GoldAccent)
                ) {
                    Text("باشگاه مشتریان (نمایشی)", color = GoldAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }

            Text(
                "عضویت‌ها و امتیاز نمایشی اتاق زندگی",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            if (lifeSummary.memberships.isEmpty()) {
                EmptyWalletBox("هنوز عضویت نمایشی‌ای در اتاق زندگی ثبت نشده است.")
            } else {
                lifeSummary.memberships.forEach { member ->
                    LifeClubMembershipCard(member)
                }
            }

            Text(
                "پیشنهادهای نمایشی اتاق زندگی (${WalletMembershipOps.numberFa(lifeSummary.offerCount)} مورد)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            if (lifeSummary.activeOffers.isEmpty()) {
                EmptyWalletBox("پیشنهاد نمایشی فعالی در اتاق زندگی وجود ندارد.")
            } else {
                lifeSummary.activeOffers.forEach { offer ->
                    LifeClubOfferCard(offer)
                }
            }

            Text(
                "کارت‌های عضویت مغازه‌های دنبال‌شده (نمایشی)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            if (followedShops.isEmpty()) {
                EmptyWalletBox("هنوز مغازه نمایشی‌ای دنبال نشده است. از صفحه محله من یک مغازه نمونه انتخاب کنید.")
            } else {
                followedShops.forEach { shop ->
                    MembershipCard(shop)
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                "پیشنهادهای ذخیره‌شده (${savedOffers.size} مورد نمایشی)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            if (savedOffers.isEmpty()) {
                EmptyWalletBox("پیشنهادی در کیف ذخیره نشده است. می‌توانید یکی از پیشنهادهای نمایشی زیر را با تأیید لمسی ذخیره کنید.")
            } else {
                savedOffers.forEach { offer ->
                    OfferCard(
                        offer = offer,
                        actionLabel = "حذف از کیف",
                        isDestructive = true,
                        onAction = { pendingDelete = offer }
                    )
                }
            }

            if (moreDemoOffers.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "سایر پیشنهادهای نمونه برای ذخیره روی گوشی (نمایشی)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldAccent
                )
                moreDemoOffers.forEach { offer ->
                    OfferCard(
                        offer = offer,
                        actionLabel = "ذخیره در کیف",
                        isDestructive = false,
                        onAction = { pendingSave = offer }
                    )
                }
            }
        }
    }

    pendingSave?.let { offer ->
        AlertDialog(
            onDismissRequest = { pendingSave = null },
            title = { Text("تأیید لمسی ذخیره پیشنهاد (نمایشی)") },
            text = {
                Text(
                    "آیا «${offer.title}» از «${offer.shopName}» با تاریخ پایان ${offer.expiresAt} فقط روی همین گوشی ذخیره شود؟"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val added = LocalWalletStore.saveOffer(context, offer.id)
                        savedIds = LocalWalletStore.savedOfferIds(context)
                        feedback = if (added) {
                            "پیشنهاد نمایشی روی گوشی ذخیره شد: ${offer.title}"
                        } else {
                            "این پیشنهاد قبلاً در کیف ذخیره شده است."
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
                        feedback = "پیشنهاد نمایشی از کیف گوشی حذف شد: ${offer.title}"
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
internal fun DemoBadgeBanner(text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = GoldAccent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            color = GoldAccent,
            fontSize = 12.sp,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun DemoTag() {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = GoldAccent.copy(alpha = 0.22f)
    ) {
        Text(
            DEMO_LABEL,
            color = GoldAccent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun MembershipCard(shop: DemoShop) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldCard),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(shop.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                DemoTag()
            }
            Text(shop.category, fontSize = 12.sp, color = SoftText)
            Text(shop.membershipStatus, fontSize = 13.sp, color = GoldAccent)
            Text("کد کارت نمایشی: ${shop.membershipCode}", fontSize = 12.sp, color = SoftText)
        }
    }
}

@Composable
internal fun OfferCard(
    offer: DemoOffer,
    actionLabel: String,
    isDestructive: Boolean,
    onAction: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldCard),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(offer.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                DemoTag()
            }
            Text(offer.shopName, fontSize = 13.sp, color = GoldAccent)
            Text(offer.detail, fontSize = 12.sp, color = SoftText)
            Text("تاریخ پایان پیشنهاد: ${offer.expiresAt}", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFFFFE082))
            if (isDestructive) {
                OutlinedButton(
                    onClick = onAction,
                    border = BorderStroke(1.dp, Color(0xFFE57373)),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(actionLabel, color = Color(0xFFFFB4B4))
                }
            } else {
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(actionLabel, color = EmeraldBg)
                }
            }
        }
    }
}

@Composable
private fun EmptyWalletBox(text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = EmeraldDeep,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text, color = SoftText, fontSize = 13.sp, modifier = Modifier.padding(14.dp))
    }
}

@Composable
private fun LifeClubMembershipCard(member: ClubMembership) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldCard),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    member.labelFa,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    WalletMembershipOps.DEMO_BADGE_FA,
                    color = GoldAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                "کد نمایشی: ${member.code} • سطح: ${member.tierFa} • امتیاز: ${WalletMembershipOps.numberFa(member.points)}",
                color = GoldAccent,
                fontSize = 13.sp
            )
            if (member.noteFa.isNotBlank()) {
                Text(member.noteFa, color = SoftText, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun LifeClubOfferCard(offer: ClubOffer) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldCard),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    offer.titleFa,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    WalletMembershipOps.DEMO_BADGE_FA,
                    color = GoldAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(offer.shopOrConditionFa, color = SoftText, fontSize = 12.sp)
            Text(
                "امتیاز موردنیاز (نمایشی): ${WalletMembershipOps.numberFa(offer.requiredPoints)}",
                color = GoldAccent,
                fontSize = 12.sp
            )
        }
    }
}

package ir.baios.toolbox.baiospage

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import ir.baios.toolbox.alerts.NeighborhoodAlertsActivity
import ir.baios.toolbox.about.AboutAppActivity
import ir.baios.toolbox.accessibility.AccessibilityActivity
import ir.baios.toolbox.favorites.FavoritesActivity
import ir.baios.toolbox.backup.LocalBackupActivity
import ir.baios.toolbox.cafe.CafeMenuActivity
import ir.baios.toolbox.care.NeighborhoodCareActivity
import ir.baios.toolbox.flowers.NeighborhoodFlowersActivity
import ir.baios.toolbox.repair.NeighborhoodRepairActivity
import ir.baios.toolbox.clubbridge.ClubChecklistActivity
import ir.baios.toolbox.club.CustomerClubActivity
import ir.baios.toolbox.dailyshopping.NeighborhoodDailyShoppingActivity
import ir.baios.toolbox.deadline.DeadlineGuardianActivity
import ir.baios.toolbox.deals.GroupBuyActivity
import ir.baios.toolbox.deposit.DepositReceiptActivity
import ir.baios.toolbox.feedback.FeedbackActivity
import ir.baios.toolbox.finance.FinanceBoxActivity
import ir.baios.toolbox.garden.RelationshipGardenActivity
import ir.baios.toolbox.gatherings.NeighborhoodGatheringsActivity
import ir.baios.toolbox.inbox.LifeInboxActivity
import ir.baios.toolbox.kitchen.NeighborhoodKitchenActivity
import ir.baios.toolbox.lifeorbit.LifeOrbitActivity
import ir.baios.toolbox.local.NeighborhoodActivity
import ir.baios.toolbox.local.WalletActivity
import ir.baios.toolbox.modules.ModulesActivity
import ir.baios.toolbox.morning.MorningReportActivity
import ir.baios.toolbox.nightly.NightlyReportActivity
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.notifications.NotificationCenterActivity
import ir.baios.toolbox.pets.NeighborhoodPetsActivity
import ir.baios.toolbox.profile.LocalProfileActivity
import ir.baios.toolbox.returning.ReturningCustomersActivity
import ir.baios.toolbox.reviews.ShopReviewsActivity
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.search.GlobalSearchActivity
import ir.baios.toolbox.secondmemory.SecondMemoryActivity
import ir.baios.toolbox.settings.AppSettingsActivity
import ir.baios.toolbox.shopmode.ShopModeActivity
import ir.baios.toolbox.simplemode.SimpleModeActivity
import ir.baios.toolbox.tinyasr.TinyAsrActivity
import ir.baios.toolbox.today.PlanMyDayActivity
import ir.baios.toolbox.tree.TreeOfLifeActivity
import ir.baios.toolbox.topics.TopicsMessagesActivity
import ir.baios.toolbox.voice.SmartHomeDemoActivity
import ir.baios.toolbox.voice.VoiceCommandsGuideActivity
import ir.baios.toolbox.voice.VoiceActivity

internal fun baiosActionClass(action: String): Class<*>? = when (action) {
    "tree" -> TreeOfLifeActivity::class.java
    "garden" -> RelationshipGardenActivity::class.java
    "second_memory" -> SecondMemoryActivity::class.java
    "plan_day" -> PlanMyDayActivity::class.java
    "morning" -> MorningReportActivity::class.java
    "nightly" -> NightlyReportActivity::class.java
    "inbox" -> LifeInboxActivity::class.java
    "orbit" -> LifeOrbitActivity::class.java
    "topics" -> TopicsMessagesActivity::class.java
    "finance" -> FinanceBoxActivity::class.java
    "shop_mode" -> ShopModeActivity::class.java
    "deposit" -> DepositReceiptActivity::class.java
    "returning" -> ReturningCustomersActivity::class.java
    "deadline" -> DeadlineGuardianActivity::class.java
    "checklist_club" -> ClubChecklistActivity::class.java
    "club" -> CustomerClubActivity::class.java
    "wallet" -> WalletActivity::class.java
    "neighborhood" -> NeighborhoodActivity::class.java
    "business_search" -> ir.baios.toolbox.businesssearch.LocalBusinessSearchActivity::class.java
    "groupbuy" -> GroupBuyActivity::class.java
    "reviews" -> ShopReviewsActivity::class.java
    "cafe" -> CafeMenuActivity::class.java
    "kitchen" -> NeighborhoodKitchenActivity::class.java
    "care" -> NeighborhoodCareActivity::class.java
    "repair" -> NeighborhoodRepairActivity::class.java
    "flowers" -> NeighborhoodFlowersActivity::class.java
    "daily_shopping" -> NeighborhoodDailyShoppingActivity::class.java
    "gatherings" -> NeighborhoodGatheringsActivity::class.java
    "alerts" -> NeighborhoodAlertsActivity::class.java
    "pets" -> NeighborhoodPetsActivity::class.java
    "modules" -> ModulesActivity::class.java
    "smart_home_demo" -> SmartHomeDemoActivity::class.java
    "voice_guide" -> VoiceCommandsGuideActivity::class.java
    "voice" -> VoiceActivity::class.java
    "settings" -> AppSettingsActivity::class.java
    "profile" -> LocalProfileActivity::class.java
    "notifications" -> NotificationCenterActivity::class.java
    "backup" -> LocalBackupActivity::class.java
    "global_search" -> GlobalSearchActivity::class.java
    "accessibility" -> AccessibilityActivity::class.java
    "favorites" -> FavoritesActivity::class.java
    "simple_mode" -> SimpleModeActivity::class.java
    "feedback" -> FeedbackActivity::class.java
    "about" -> AboutAppActivity::class.java
    "tinyasr" -> TinyAsrActivity::class.java
    "jalali_calendar" -> ir.baios.toolbox.roomcalendar.RoomCalendarActivity::class.java
    "smart_reminder" -> ir.baios.toolbox.reminders.RoomRemindersActivity::class.java
    "my_week" -> ir.baios.toolbox.week.MyWeekActivity::class.java
    "onboarding" -> ir.baios.toolbox.onboarding.OnboardingTourActivity::class.java
    "order_queue" -> ir.baios.toolbox.orders.OrderQueueActivity::class.java
    "partner_shops" -> ir.baios.toolbox.partners.PartnerShopsActivity::class.java
    "capacity_ticket" -> ir.baios.toolbox.tickets.CapacityTicketActivity::class.java
    "open_slots" -> ir.baios.toolbox.slots.OpenSlotsTodayActivity::class.java
    "shop_visibility" -> ir.baios.toolbox.visibility.ShopVisibilityActivity::class.java
    "shopping_goal" -> ir.baios.toolbox.goals.ShoppingGoalActivity::class.java
    "trust_receipts" -> ir.baios.toolbox.trust.TrustReceiptsActivity::class.java
    "neighbor_baskets" -> ir.baios.toolbox.baskets.NeighborBasketsActivity::class.java
    "carpool" -> ir.baios.toolbox.carpool.NeighborhoodCarpoolActivity::class.java
    "classes" -> ir.baios.toolbox.classes.NeighborhoodClassesActivity::class.java
    "discover_shop" -> ir.baios.toolbox.discover.DiscoverNewShopActivity::class.java
    "lost_found" -> ir.baios.toolbox.lostfound.LostFoundActivity::class.java
    "neighbor_market" -> ir.baios.toolbox.market.NeighborMarketActivity::class.java
    "neighbor_service" -> ir.baios.toolbox.services.NeighborServiceActivity::class.java
    "sports" -> ir.baios.toolbox.sports.NeighborhoodSportsActivity::class.java
    "neighborhood_calendar" -> ir.baios.toolbox.calendar.NeighborhoodCalendarActivity::class.java
    "needs" -> ir.baios.toolbox.deals.NeedsActivity::class.java
    "neighborhood_map" -> ir.baios.toolbox.trust.NeighborhoodMapActivity::class.java
    "why_message" -> ir.baios.toolbox.privacy.WhyThisMessageActivity::class.java
    "smart_storefront" -> ir.baios.toolbox.storefront.SmartStorefrontActivity::class.java
    "subscriptions" -> ir.baios.toolbox.subscriptions.SubscriptionManagerActivity::class.java
    "sales_lab" -> ir.baios.toolbox.saleslab.SalesLabActivity::class.java
    "repeat_radar" -> ir.baios.toolbox.repeatradar.RepeatRadarActivity::class.java
    "reward_architect" -> ir.baios.toolbox.reward.RewardArchitectActivity::class.java
    "campaign_network" -> ir.baios.toolbox.campaignnetwork.CampaignNetworkActivity::class.java
    "digital_employees" -> ir.baios.toolbox.dwp.DigitalEmployeesActivity::class.java
    "phone_test_checklist" -> ir.baios.toolbox.phonetest.PhoneTestChecklistActivity::class.java
    "backup_audit" -> ir.baios.toolbox.backup.BackupAuditActivity::class.java
    "smart_qr_loyalty" -> ir.baios.toolbox.club.SmartQrLoyaltyActivity::class.java
    else -> null
}

/** صفحه بایوس: فقط قابلیت‌های نهایی‌شده و تصویب‌شده رزا؛ جزو برنامه‌اند. */
class BaiosPageActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                BaiosPageScreen(
                    onBack = { finish() },
                    onFuture = {
                        startActivity(Intent(this, FutureCapabilitiesActivity::class.java))
                    },
                    onAction = { action -> openCapability(action) }
                )
            }
        }
    }
}

/** آیکون ششم: «قابلیت‌های آتی»؛ مرکز سامان‌دهی قابلیت‌های نهایی‌نشده. */
class FutureCapabilitiesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                FutureCapabilitiesScreen(
                    onBack = { finish() },
                    onAction = { action -> openCapability(action) }
                )
            }
        }
    }
}

private fun ComponentActivity.openCapability(action: String) {
    val cls = baiosActionClass(action) ?: return
    val intent = Intent(this, cls)
    if (action == "second_memory") {
        intent.putExtra(SecondMemoryActivity.EXTRA_ROOM_ID, AppRoom.LIFE.id)
    }
    startActivity(intent)
}

@Composable
private fun CapabilityCard(passport: CapabilityPassport, onAction: (String) -> Unit) {
    val item = passport.item
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
            .clickable(enabled = item.action != null) { item.action?.let(onAction) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                item.title, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                color = Nava.OnSurface, modifier = Modifier.weight(1f)
            )
            Text(
                item.status.titleFa, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                color = when (item.status) {
                    BaiosStatus.BUILT -> Nava.PrimaryContainer
                    BaiosStatus.PARTIAL -> Nava.Primary
                    BaiosStatus.SOON -> Nava.OnSurfaceVariant
                }
            )
        }
        Text(item.routeFa, fontSize = 12.sp, color = Nava.OnSurfaceVariant)
        Text(
            "گروه اصلی: ${passport.audience.titleFa}",
            fontSize = 13.sp, fontWeight = FontWeight.Bold,
            color = if (passport.audience == CapabilityAudience.BUSINESS) Nava.Primary else Nava.PrimaryContainer
        )
        Text(
            "شناسنامه: گروه ${passport.groupFa} • مخاطب ${passport.audienceFa} • لایه ${passport.layer.titleFa}",
            fontSize = 12.sp, color = Nava.OnSurfaceVariant
        )
        Text("قدم بعدی: ${passport.nextStepFa}", fontSize = 12.sp, color = Nava.OnSurfaceVariant)
        Text(
            "معیار انتقال: ${passport.promotionCriterionFa}",
            fontSize = 12.sp, color = Nava.OnSurfaceVariant
        )
    }
}


@Composable
private fun ProductBadge(text: String, color: Color) {
    Text(
        text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.82f))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    )
}

@Composable
private fun QrGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val cell = size.minDimension / 9f
        fun square(x: Int, y: Int, w: Int = 1, h: Int = 1, color: Color = Color.White) {
            drawRect(color, Offset(x * cell, y * cell), Size(w * cell, h * cell))
        }
        listOf(0 to 0, 6 to 0, 0 to 6).forEach { (x, y) ->
            square(x, y, 3, 3); square(x + 1, y + 1, 1, 1, Color(0xFF063B2E))
        }
        listOf(4 to 0, 5 to 2, 4 to 4, 6 to 4, 8 to 4, 4 to 6, 6 to 6, 7 to 7, 5 to 8, 8 to 8, 3 to 5, 8 to 6)
            .forEach { (x, y) -> square(x, y) }
    }
}

@Composable
private fun BaiosProductCards(onAction: (String) -> Unit) {
    Text("محصول‌های بایوس", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
    // Product 1: Smart QR Loyalty, approved by rosa as the first BAIOS product.
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF063B2E), Color(0xFF0B7A55), Color(0xFF7A5510))))
            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
            .clickable { onAction("smart_qr_loyalty") }.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                ProductBadge("محصول اول بایوس", Color(0xFF0B7A55))
                Text("باشگاه مشتریان QR", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("عضویت بدون نصب اجباری، امتیاز، پاداش و کارت دیجیتال", fontSize = 13.sp, color = Color.White.copy(alpha = 0.88f))
            }
            Box(
                Modifier.clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.14f)).padding(12.dp)
            ) { QrGlyph(Modifier.size(76.dp)) }
        }
        Text("اسکن QR  •  دفتر امتیاز امن  •  محیط فروشنده  •  کارمند دیجیتال باشگاه",
            fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFE7A8))
        Text("پایلوت نمایشی همدان با داده ساختگی؛ بدون پرداخت و داده واقعی",
            fontSize = 12.sp, color = Color.White.copy(alpha = 0.82f))
        Text("باز کردن باشگاه ←", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
    // Product 2: Smart Neighborhood, approved by rosa after Dat's audit.
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF1B1040), Color(0xFF4C1D95), Color(0xFF0B7A55))))
            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
            .clickable { onAction("business_search") }.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                ProductBadge("محصول دوم بایوس", Color(0xFF4C1D95))
                Text("محله هوشمند من", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("جست‌وجوی کسب‌وکار همدان، پیشنهاد امروز و مسیر تا مغازه", fontSize = 13.sp, color = Color.White.copy(alpha = 0.88f))
            }
            Box(
                Modifier.clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.14f)).padding(12.dp)
            ) { Text("⌖", fontSize = 54.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFE7A8)) }
        }
        Text("جست‌وجوی فارسی و بودجه  •  رتبه‌بندی بدون اثر تبلیغ  •  پیشنهاد معتبر  •  باشگاه QR",
            fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFE7A8))
        Text("پایلوت نمایشی همدان؛ داده OpenStreetMap تأییدنشده و بدون پرداخت و داده واقعی",
            fontSize = 12.sp, color = Color.White.copy(alpha = 0.82f))
        Text("باز کردن محله هوشمند ←", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
private fun BaiosPageScreen(onBack: () -> Unit, onFuture: () -> Unit, onAction: (String) -> Unit) {
    val finalized = finalizedCapabilityPassports().filter { it.item.id !in setOf("smart-qr-loyalty", "business-search") }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("بایوس", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                    Text(
                        "اینجا فقط قابلیت‌های نهایی‌شده و تصویب‌شده قرار می‌گیرند و جزو برنامه حساب می‌شوند.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant
                    )
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
            }
            BaiosProductCards(onAction)
            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "قانون انتقال", fontSize = 17.sp,
                    fontWeight = FontWeight.Bold, color = Nava.Primary
                )
                Text(
                    "هر قابلیت در «قابلیت‌های آتی» می‌ماند تا نهایی شود و تصویب شود؛ " +
                        "بعد به جای مشخص‌شده در همین صفحه بایوس منتقل و از «قابلیت‌های آتی» حذف می‌شود.",
                    fontSize = 13.sp, color = Nava.OnSurfaceVariant
                )
                TextButton(onClick = onFuture) {
                    Text("دیدن قابلیت‌های آتی", color = Nava.Primary)
                }
            }
            if (finalized.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "محصول‌های تصویب‌شده بالای همین صفحه‌اند.",
                        fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface
                    )
                    Text(
                        "بقیه قابلیت‌ها با وضعیت و شناسنامه در آیکون ششم «قابلیت‌های آتی» نگه داشته شده‌اند؛ هیچ‌کدام حذف نشده است.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant
                    )
                }
            } else {
                capabilityGroupsFa.forEach { group ->
                    val items = finalized.filter { it.groupFa == group }
                    if (items.isNotEmpty()) {
                        Column(
                            Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                group, fontSize = 17.sp,
                                fontWeight = FontWeight.Bold, color = Nava.Primary
                            )
                            items.forEach { CapabilityCard(it, onAction) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FutureCapabilitiesScreen(onBack: () -> Unit, onAction: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var selectedLayer by remember { mutableStateOf<CapabilityLayer?>(null) }
    var selectedAudience by remember { mutableStateOf<CapabilityAudience?>(null) }
    val all = futureCapabilityPassports()
    val visible = all.filter { passport ->
        (selectedAudience == null || passport.audience == selectedAudience) &&
            (selectedLayer == null || passport.layer == selectedLayer) &&
            (query.isBlank() ||
                passport.item.title.contains(query.trim()) ||
                passport.groupFa.contains(query.trim()) ||
                passport.audience.titleFa.contains(query.trim()) ||
                passport.item.routeFa.contains(query.trim()))
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "قابلیت‌های آتی", fontSize = 24.sp,
                        fontWeight = FontWeight.Bold, color = Nava.OnSurface
                    )
                    Text(
                        "هر قابلیت اینجا شناسنامه، گروه، لایه و قدم بعدی دارد. پس از نهایی‌شدن و تصویب، " +
                            "به صفحه بایوس منتقل و از اینجا حذف می‌شود.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant
                    )
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("جست‌وجوی قابلیت") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "گروه اصلی", fontSize = 17.sp,
                    fontWeight = FontWeight.Bold, color = Nava.Primary
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(
                        onClick = { selectedAudience = null },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            "همه (${all.size})",
                            color = if (selectedAudience == null) Nava.PrimaryContainer else Nava.Primary,
                            fontSize = 13.sp
                        )
                    }
                    CapabilityAudience.entries.forEach { audience ->
                        TextButton(
                            onClick = { selectedAudience = audience },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                "${audience.titleFa} (${all.count { it.audience == audience }})",
                                color = if (selectedAudience == audience) Nava.PrimaryContainer else Nava.Primary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
                CapabilityAudience.entries.forEach { audience ->
                    Text(
                        "${audience.titleFa}: ${audience.descriptionFa}",
                        fontSize = 12.sp, color = Nava.OnSurfaceVariant
                    )
                }
            }
            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "چهار لایه", fontSize = 17.sp,
                    fontWeight = FontWeight.Bold, color = Nava.Primary
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(
                        onClick = { selectedLayer = null },
                        modifier = Modifier.weight(1f)
                    ) { Text("همه (${all.size})", color = Nava.Primary, fontSize = 12.sp) }
                    CapabilityLayer.entries.forEach { layer ->
                        TextButton(
                            onClick = { selectedLayer = layer },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                "${layer.titleFa} (${all.count { it.layer == layer }})",
                                color = if (selectedLayer == layer) Nava.PrimaryContainer else Nava.Primary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                CapabilityLayer.entries.forEach { layer ->
                    Text(
                        "${layer.titleFa}: ${layer.descriptionFa}",
                        fontSize = 12.sp, color = Nava.OnSurfaceVariant
                    )
                }
            }
            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "زنجیره‌های اتصال", fontSize = 17.sp,
                    fontWeight = FontWeight.Bold, color = Nava.Primary
                )
                capabilityChainsFa.forEach { chain ->
                    Text(chain, fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                }
            }
            if (visible.isEmpty()) {
                Text(
                    "قابلیتی با این جست‌وجو پیدا نشد.",
                    fontSize = 14.sp, color = Nava.OnSurfaceVariant
                )
            }
            CapabilityAudience.entries.forEach { audience ->
                val audienceItems = visible.filter { it.audience == audience }
                if (audienceItems.isNotEmpty()) {
                    Text(
                        "قابلیت‌های ${audience.titleFa} (${audienceItems.size})",
                        fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface
                    )
                    capabilityGroupsFa.forEach { group ->
                        val items = audienceItems.filter { it.groupFa == group }
                        if (items.isNotEmpty()) {
                            Column(
                                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "$group (${items.size})", fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold, color = Nava.Primary
                                )
                                items.forEach { CapabilityCard(it, onAction) }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

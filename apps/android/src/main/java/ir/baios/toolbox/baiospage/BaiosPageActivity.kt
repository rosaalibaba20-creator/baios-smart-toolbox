package ir.baios.toolbox.baiospage

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import ir.baios.toolbox.alerts.NeighborhoodAlertsActivity
import ir.baios.toolbox.accessibility.AccessibilityActivity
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
    else -> null
}

/** صفحه بایوس: همه قابلیت‌های نسخه‌های قبل، دسته‌بندی و خلوت، با وضعیت و مسیر. */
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
                    onAction = { action ->
                        val cls = baiosActionClass(action)
                        val cls = when (action) {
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
                            "accessibility" -> AccessibilityActivity::class.java
                            "simple_mode" -> SimpleModeActivity::class.java
                            else -> null
                        }
                        if (cls != null) {
                            val intent = Intent(this, cls)
                            if (action == "second_memory") {
                                intent.putExtra(SecondMemoryActivity.EXTRA_ROOM_ID, AppRoom.LIFE.id)
                            }
                            startActivity(intent)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun BaiosPageScreen(onBack: () -> Unit, onAction: (String) -> Unit) {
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
                        "همه قابلیت‌های نسخه‌های قبل اینجا نگه داشته شده‌اند تا دسته‌دسته به حسابشان برسیم؛ هیچ‌کدام حذف نشده است.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant
                    )
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
            }
            baiosCatalog().forEach { category ->
                Column(
                    Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(category.title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                    category.items.forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
                                .clickable(enabled = item.action != null) {
                                    item.action?.let(onAction)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(item.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                                Text(item.routeFa, fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                            }
                            Text(
                                item.status.titleFa, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                color = when (item.status) {
                                    BaiosStatus.BUILT -> Nava.PrimaryContainer
                                    BaiosStatus.PARTIAL -> Nava.Primary
                                    BaiosStatus.SOON -> Nava.OnSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

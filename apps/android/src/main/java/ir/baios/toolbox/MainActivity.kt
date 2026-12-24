package ir.baios.toolbox

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.deals.GroupBuyActivity
import ir.baios.toolbox.deals.NeedsActivity
import ir.baios.toolbox.local.NeighborhoodActivity
import ir.baios.toolbox.local.WalletActivity
import ir.baios.toolbox.modules.ModulesActivity
import ir.baios.toolbox.reviews.ShopReviewsActivity
import ir.baios.toolbox.slots.OpenSlotsTodayActivity
import ir.baios.toolbox.today.PlanMyDayActivity
import ir.baios.toolbox.ui.ToolboxRoute
import ir.baios.toolbox.voice.VoiceActivity
import ir.baios.toolbox.week.MyWeekActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Pure banner rotation so it can be unit-tested without a device. */
internal fun nextBannerIndex(current: Int, count: Int): Int =
    if (count <= 0) 0 else (current + 1) % count

private data class HomeBanner(val title: String, val body: String, val emoji: String, val colors: List<Color>)

private val homeBanners = listOf(
    HomeBanner(
        "بایوس؛ دستیار هوشمند زندگی و محله",
        "ابزارهای سریع گوشی، باشگاه مغازه‌های محله و پیشنهادهای مفید، همه در یک اپ.",
        "🌿",
        listOf(Color(0xFF083C2F), Color(0xFF159A73))
    ),
    HomeBanner(
        "پیشنهاد درست، نزدیک تو، بدون مزاحمت",
        "فقط پیشنهادهایی که خودت انتخاب کرده‌ای؛ با دلیل روشن و برچسب مشخص.",
        "🎁",
        listOf(Color(0xFF7A2D12), Color(0xFFE06A2C))
    ),
    HomeBanner(
        "۲۰۰ ابزار دم دست توست",
        "از یادداشت و تقویم تا ابزار عکس و سند؛ برای باز کردنشان آیکون قرمز پایین را بزن.",
        "🧰",
        listOf(Color(0xFF3B2A7A), Color(0xFF7A5CFF))
    ),
    HomeBanner(
        "باشگاه مشتریان محله‌ات",
        "مغازه‌های همسایه را دنبال کن و ظرفیت خالی و تخفیف‌هایشان را زودتر ببین.",
        "🏘️",
        listOf(Color(0xFF8A1450), Color(0xFFE0457B))
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            var showTools by rememberSaveable { mutableStateOf(false) }
            BackHandler(enabled = showTools) { showTools = false }
            Box(Modifier.fillMaxSize().background(Color(0xFFF7F3EA))) {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        if (showTools) {
                            ToolboxRoute()
                        } else {
                            HomeScreen(
                                onOpenTools = { showTools = true },
                                open = { cls -> startActivity(Intent(this@MainActivity, cls)) }
                            )
                        }
                    }
                    BottomNav(
                        showTools = showTools,
                        onHome = { showTools = false },
                        onTools = { showTools = true },
                        onNeighborhood = {
                            startActivity(Intent(this@MainActivity, NeighborhoodActivity::class.java))
                        },
                        onWallet = {
                            startActivity(Intent(this@MainActivity, WalletActivity::class.java))
                        }
                    )
                }
                // Golden microphone, always within reach above the bottom nav.
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 92.dp)
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFFFFDF8A), Color(0xFFEAA92E))))
                        .semantics { contentDescription = "فرمان صوتی"; role = Role.Button }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false, radius = 40.dp)
                        ) {
                            startActivity(Intent(this@MainActivity, VoiceActivity::class.java))
                        }
                        .testTag("home-mic"),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🎙️", fontSize = 28.sp)
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(onOpenTools: () -> Unit, open: (Class<*>) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column {
            Text("بایوس", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF17352A))
            Text("ابزار هوشمند زندگی و محله", fontSize = 13.sp, color = Color(0xFF5C4E33))
        }
        BannerCarousel()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickTool("🔦", "چراغ‌قوه", Modifier.weight(1f)) { open(VoiceActivity::class.java) }
            QuickTool("🕰️", "ساعت", Modifier.weight(1f)) { open(VoiceActivity::class.java) }
            QuickTool("🔋", "باتری", Modifier.weight(1f)) { open(VoiceActivity::class.java) }
            QuickTool("📳", "ویبره", Modifier.weight(1f)) { open(VoiceActivity::class.java) }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "امروز برای تو",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF17352A),
                modifier = Modifier.weight(1f)
            )
            Text(
                "همه ابزارها ←",
                fontSize = 13.sp,
                color = Color(0xFF0E7A5B),
                modifier = Modifier.clickable { onOpenTools() }
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HomeCard(
                    "🌅", "امروزم را بچین", "سه کار مهم امروز، ساده و روشن",
                    listOf(Color(0xFFFFF3CF), Color(0xFFFFE2A1)), Modifier.weight(1f)
                ) { open(PlanMyDayActivity::class.java) }
                HomeCard(
                    "👛", "کیف عضویت", "مغازه‌های محله و پیشنهادهای ذخیره‌شده",
                    listOf(Color(0xFFDFF3FF), Color(0xFFBFE6FF)), Modifier.weight(1f)
                ) { open(WalletActivity::class.java) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HomeCard(
                    "🎟️", "ظرفیت خالی امروز", "فرصت‌های نزدیک، بدون مزاحمت",
                    listOf(Color(0xFFFFE3EC), Color(0xFFFFC9DA)), Modifier.weight(1f)
                ) { open(OpenSlotsTodayActivity::class.java) }
                HomeCard(
                    "🌿", "هفته من", "علاقه‌ها و انتخاب‌های خودت",
                    listOf(Color(0xFFE5DCFF), Color(0xFFCFC0FF)), Modifier.weight(1f)
                ) { open(MyWeekActivity::class.java) }
            }
        }
        // The remaining sections stay reachable, as small colourful chips.
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionChip("🧩 انتخاب بخش‌ها", Modifier.weight(1f)) { open(ModulesActivity::class.java) }
                SectionChip("محله من", Modifier.weight(1f)) { open(NeighborhoodActivity::class.java) }
                SectionChip("اعلام نیاز", Modifier.weight(1f)) { open(NeedsActivity::class.java) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionChip("خرید گروهی", Modifier.weight(1f)) { open(GroupBuyActivity::class.java) }
                SectionChip("امتیاز و نظر مغازه", Modifier.weight(1f)) { open(ShopReviewsActivity::class.java) }
                SectionChip("🎙 فرمان صوتی", Modifier.weight(1f)) { open(VoiceActivity::class.java) }
            }
        }
        Spacer(Modifier.height(56.dp))
    }
}

@Composable
private fun BannerCarousel() {
    val pagerState = rememberPagerState(pageCount = { homeBanners.size })
    val scope = rememberCoroutineScope()
    var paused by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(pagerState.currentPage, paused) {
        if (paused) return@LaunchedEffect
        delay(3500)
        val next = nextBannerIndex(pagerState.currentPage, homeBanners.size)
        pagerState.animateScrollToPage(next)
    }
    Box(Modifier.fillMaxWidth().testTag("home-banners")) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
            val banner = homeBanners[page]
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(Brush.linearGradient(banner.colors))
                    .padding(22.dp)
            ) {
                Column(Modifier.fillMaxWidth(0.78f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        banner.title,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        lineHeight = 34.sp
                    )
                    Text(banner.body, fontSize = 14.sp, color = Color.White, lineHeight = 28.sp)
                }
                Text(
                    banner.emoji,
                    fontSize = 64.sp,
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 8.dp)
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.25f))
                .semantics {
                    contentDescription = if (paused) "پخش خودکار بنرها" else "توقف ورق خوردن بنرها"
                    role = Role.Button
                }
                .clickable { paused = !paused }
                .testTag("banner-pause"),
            contentAlignment = Alignment.Center
        ) {
            Text(if (paused) "▶" else "⏸", fontSize = 18.sp, color = Color.White)
        }
        Row(
            Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            homeBanners.indices.forEach { index ->
                val selected = pagerState.currentPage == index
                Box(
                    Modifier
                        .size(48.dp)
                        .semantics {
                            contentDescription = "بنر ${index + 1} از ${homeBanners.size}"
                            role = Role.Button
                            this.selected = selected
                        }
                        .clickable { scope.launch { pagerState.animateScrollToPage(index) } },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .height(8.dp)
                            .width(if (selected) 22.dp else 8.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (selected) Color(0xFFFFD873) else Color.White.copy(alpha = 0.4f))
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickTool(emoji: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .semantics { contentDescription = label; role = Role.Button }
            .clickable { onClick() }
            .padding(vertical = 13.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(emoji, fontSize = 25.sp)
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF17352A))
    }
}

@Composable
private fun HomeCard(
    emoji: String,
    title: String,
    body: String,
    colors: List<Color>,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier
            .height(140.dp)
            .clip(RoundedCornerShape(26.dp))
            .semantics { contentDescription = title; role = Role.Button }
            .background(Brush.linearGradient(colors))
            .clickable { onClick() }
            .padding(17.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(emoji, fontSize = 34.sp)
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF17352A))
        Text(body, fontSize = 12.sp, color = Color(0xFF3E5247), lineHeight = 20.sp)
    }
}

@Composable
private fun SectionChip(label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .semantics { contentDescription = label; role = Role.Button }
            .clickable { onClick() }
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0E5C46),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun BottomNav(
    showTools: Boolean,
    onHome: () -> Unit,
    onTools: () -> Unit,
    onNeighborhood: () -> Unit,
    onWallet: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xFF102F27))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavItem("⌂", "خانه", selected = !showTools, modifier = Modifier.weight(1f), onClick = onHome)
        // The red toolbox icon is the one entry to all tools.
        Column(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(19.dp))
                .semantics {
                    contentDescription = "جعبه ابزار"
                    role = Role.Tab
                    selected = showTools
                }
                .clickable { onTools() }
                .padding(vertical = 4.dp)
                .testTag("nav-toolbox"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFD92B2B)),
                contentAlignment = Alignment.Center
            ) {
                Text("🧰", fontSize = 24.sp)
            }
            Text(
                "جعبه ابزار",
                fontSize = 12.sp,
                fontWeight = if (showTools) FontWeight.Bold else FontWeight.Normal,
                color = if (showTools) Color(0xFFFFD873) else Color(0xFFB9D2C7)
            )
        }
        NavItem("🏘️", "محله من", selected = false, modifier = Modifier.weight(1f), onClick = onNeighborhood)
        NavItem("👛", "کیف من", selected = false, modifier = Modifier.weight(1f), onClick = onWallet)
    }
}

@Composable
private fun NavItem(
    emoji: String,
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier
            .clip(RoundedCornerShape(19.dp))
            .background(if (selected) Color(0xFFFFD873) else Color.Transparent)
            .semantics {
                contentDescription = label
                role = Role.Tab
                this.selected = selected
            }
            .clickable { onClick() }
            .padding(vertical = 7.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(emoji, fontSize = 21.sp)
        Text(
            label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) Color(0xFF17352A) else Color(0xFFB9D2C7)
        )
    }
}

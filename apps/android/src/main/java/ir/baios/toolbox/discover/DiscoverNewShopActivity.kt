package ir.baios.toolbox.discover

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
import androidx.compose.runtime.mutableIntStateOf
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

private val DiscBg = AuroraPalette.Ink
private val DiscCard = AuroraPalette.ReadingPanel
private val DiscDeep = AuroraPalette.Inset
private val DiscGold = AuroraPalette.Lime
private val DiscSoftText = AuroraPalette.Text
private val DiscWarn = Color(0xFFFFD180)

class DiscoverNewShopActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                DiscoverNewShopScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun DiscoverNewShopScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    val baseWeek = remember { DiscoverShopOps.currentWeekIndex() }
    var weekOffset by remember { mutableIntStateOf(0) }
    var followedIds by remember { mutableStateOf(LocalDiscoverShopStore.followedIds(context)) }
    var pendingFollow by remember { mutableStateOf<WeeklyNewShop?>(null) }
    var pendingUnfollow by remember { mutableStateOf<WeeklyNewShop?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val weekOptions = listOf(0 to "این هفته", -1 to "هفته قبل", -2 to "دو هفته قبل")
    val featured = DiscoverShopOps.featuredShopForWeek(baseWeek + weekOffset)
    val isFollowed = featured.id in followedIds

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
                        "کشف مغازه تازه (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = DiscGold
                    )
                    Text(
                        "هر هفته یک مغازه تازه نمایشی محله با دلیل معرفی و پیشنهاد آشنایی.",
                        fontSize = 12.sp,
                        color = DiscSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = DiscGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DiscGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, DiscGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — همه مغازه‌ها، دلیل‌ها و پیشنهادهای آشنایی مصنوعی هستند. دنبال کردن فقط با تأیید لمسی و روی همین گوشی انجام می‌شود و هیچ داده‌ای به مغازه نمی‌رود.",
                    color = DiscGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DiscDeep,
                    border = BorderStroke(1.dp, DiscGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(weekOptions, key = { it.first }) { (offset, label) ->
                    FilterChip(
                        selected = weekOffset == offset,
                        onClick = { weekOffset = offset },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DiscGold,
                            selectedLabelColor = DiscBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DiscCard),
                border = BorderStroke(1.5.dp, DiscGold.copy(alpha = if (isFollowed) 0.9f else 0.45f)),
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
                                "پیشنهاد ویژه این هفته",
                                fontSize = 11.sp,
                                color = DiscGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                featured.name,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = DiscGold.copy(alpha = 0.22f)) {
                            Text(
                                DISCOVER_DEMO_LABEL,
                                color = DiscGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text("${featured.category} • ${featured.distanceLabel}", fontSize = 12.sp, color = DiscSoftText)

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DiscDeep,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("دلیل معرفی:", color = DiscGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(featured.reason, color = Color.White, fontSize = 13.sp)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DiscDeep,
                        border = BorderStroke(1.dp, DiscGold.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(featured.introOfferTitle, color = DiscGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("مهلت: ${featured.expiresAt}", color = DiscWarn, fontSize = 12.sp)
                            Text("شرایط: ${featured.introOfferTerms}", color = DiscSoftText, fontSize = 11.sp)
                        }
                    }

                    if (isFollowed) {
                        Text(
                            "این مغازه به‌صورت نمایشی فقط روی گوشی دنبال می‌شود.",
                            fontSize = 12.sp,
                            color = Color(0xFFE5FFA4),
                            fontWeight = FontWeight.Medium
                        )
                        OutlinedButton(
                            onClick = { pendingUnfollow = featured },
                            border = BorderStroke(1.dp, Color(0xFFE57373)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("لغو دنبال کردن (نمایشی)", color = Color(0xFFFFB4B4))
                        }
                    } else {
                        Button(
                            onClick = { pendingFollow = featured },
                            colors = ButtonDefaults.buttonColors(containerColor = DiscGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("دنبال کردن نمایشی روی گوشی", color = DiscBg, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Text(
                "مغازه‌های تازه دنبال‌شده روی گوشی: ${followedIds.size} مورد نمایشی",
                fontSize = 13.sp,
                color = DiscSoftText
            )
        }
    }

    pendingFollow?.let { shop ->
        AlertDialog(
            onDismissRequest = { pendingFollow = null },
            title = { Text("تأیید لمسی دنبال کردن (نمایشی)") },
            text = {
                Text(
                    "آیا «${shop.name}» فقط روی همین گوشی دنبال شود؟\n\n" +
                        "هیچ داده‌ای به این مغازه ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalDiscoverShopStore.follow(context, shop.id)
                        followedIds = LocalDiscoverShopStore.followedIds(context)
                        feedback = "«${shop.name}» با تأیید لمسی فقط روی گوشی دنبال شد (نمایشی)."
                        pendingFollow = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DiscGold)
                ) {
                    Text("تأیید و دنبال کردن", color = DiscBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingFollow = null }) { Text("انصراف") }
            }
        )
    }

    pendingUnfollow?.let { shop ->
        AlertDialog(
            onDismissRequest = { pendingUnfollow = null },
            title = { Text("تأیید لمسی لغو دنبال کردن (نمایشی)") },
            text = { Text("آیا دنبال کردن نمایشی «${shop.name}» از روی همین گوشی لغو شود؟") },
            confirmButton = {
                Button(
                    onClick = {
                        LocalDiscoverShopStore.unfollow(context, shop.id)
                        followedIds = LocalDiscoverShopStore.followedIds(context)
                        feedback = "دنبال کردن نمایشی «${shop.name}» لغو شد."
                        pendingUnfollow = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                ) {
                    Text("تأیید و لغو", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUnfollow = null }) { Text("انصراف") }
            }
        )
    }
}

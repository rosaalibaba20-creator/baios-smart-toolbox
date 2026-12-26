package ir.baios.toolbox.reviews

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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

private val RevBg = AuroraPalette.Ink
private val RevCard = AuroraPalette.ReadingPanel
private val RevDeep = AuroraPalette.Inset
private val RevGold = AuroraPalette.Lime
private val RevSoftText = AuroraPalette.Text
private val RevWarn = Color(0xFFFFD180)

class ShopReviewsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                ShopReviewsScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun ShopReviewsScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var selectedShopId by remember { mutableStateOf(ReviewsDemoCatalog.shops.first().id) }
    var userReviews by remember { mutableStateOf(LocalShopReviewsStore.userReviews(context)) }
    var selectedStars by remember { mutableIntStateOf(5) }
    var commentInput by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }

    val activeShop = ReviewsDemoCatalog.shopById(selectedShopId) ?: ReviewsDemoCatalog.shops.first()
    val allReviews = ShopReviewsOps.combinedReviews(activeShop, userReviews)
    val avg = ShopReviewsOps.averageStars(activeShop, userReviews)
    val totalCount = ShopReviewsOps.reviewCount(activeShop, userReviews)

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
                        "امتیاز و نظر مشتری (نمایشی)",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = RevGold
                    )
                    Text(
                        "ستاره‌ها، نظرهای نمونه و پاسخ مغازه‌ها همگی نمایشی و محلی هستند.",
                        fontSize = 12.sp,
                        color = RevSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = RevGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RevGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, RevGold.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "قانون شفافیت (نمایشی)",
                        color = RevGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        ANTI_FAKE_POLICY_TEXT,
                        color = RevWarn,
                        fontSize = 12.sp
                    )
                }
            }

            feedback?.let { message ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RevDeep,
                    border = BorderStroke(1.dp, RevGold.copy(alpha = 0.5f)),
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

            Text("انتخاب مغازه نمایشی:", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ReviewsDemoCatalog.shops, key = { it.id }) { shop ->
                    FilterChip(
                        selected = shop.id == activeShop.id,
                        onClick = {
                            selectedShopId = shop.id
                            feedback = null
                        },
                        label = { Text(shop.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RevGold,
                            selectedLabelColor = RevBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = RevCard),
                border = BorderStroke(1.dp, RevGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(activeShop.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        DemoBadge()
                    }
                    Text(activeShop.category, fontSize = 12.sp, color = RevSoftText)
                    Text(
                        "میانگین ستاره (نمایشی): ★ $avg از ۵  •  شمار نظرها: $totalCount",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = RevGold
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = RevCard),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "ثبت ستاره و نظر فقط روی گوشی (نمایشی)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(1, 2, 3, 4, 5)) { star ->
                            FilterChip(
                                selected = selectedStars == star,
                                onClick = { selectedStars = star },
                                label = { Text("★ $star") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RevGold,
                                    selectedLabelColor = RevBg,
                                    labelColor = Color.White
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = commentInput,
                        onValueChange = { commentInput = it },
                        label = { Text("نظر شما درباره این مغازه نمایشی") },
                        placeholder = { Text("تجربه خود را بنویسید (فقط روی همین گوشی ذخیره می‌شود)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = RevGold,
                            unfocusedBorderColor = RevSoftText.copy(alpha = 0.4f),
                            focusedLabelColor = RevGold,
                            unfocusedLabelColor = RevSoftText
                        )
                    )
                    Button(
                        onClick = {
                            if (LocalShopReviewsStore.submitReview(context, activeShop.id, selectedStars, commentInput)) {
                                userReviews = LocalShopReviewsStore.userReviews(context)
                                feedback = "نظر شما با ★$selectedStars فقط روی همین گوشی ثبت شد و حذف نمی‌شود."
                                commentInput = ""
                            } else {
                                feedback = "لطفاً متن نظر را بنویسید."
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RevGold)
                    ) {
                        Text("ثبت نظر روی گوشی (نمایشی)", color = RevBg, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Text(
                "نظرهای مشتریان و پاسخ مغازه ($totalCount نظر نمایشی)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            allReviews.forEach { review ->
                ReviewCard(review)
            }
        }
    }
}

@Composable
private fun ReviewCard(review: ShopReviewEntry) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = RevCard),
        border = BorderStroke(
            1.dp,
            if (review.stars <= 2) RevWarn.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.12f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(review.author, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                DemoBadge()
            }
            Text(
                "امتیاز: ${"★".repeat(review.stars)} (${review.stars} از ۵)",
                fontSize = 12.sp,
                color = RevGold
            )
            Text(review.comment, fontSize = 13.sp, color = RevSoftText)
            if (review.stars <= 2) {
                Text(
                    "سیاست شفافیت: نظر واقعی انتقادی حذف نمی‌شود.",
                    fontSize = 11.sp,
                    color = RevWarn
                )
            }
            review.shopReply?.let { reply ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RevDeep,
                    border = BorderStroke(1.dp, RevGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        reply,
                        color = RevSoftText,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DemoBadge() {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = RevGold.copy(alpha = 0.22f)
    ) {
        Text(
            REVIEWS_DEMO_LABEL,
            color = RevGold,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

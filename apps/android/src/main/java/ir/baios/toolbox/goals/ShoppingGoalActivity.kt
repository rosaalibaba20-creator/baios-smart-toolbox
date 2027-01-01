package ir.baios.toolbox.goals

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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

private val GoalBg = AuroraPalette.Ink
private val GoalCard = AuroraPalette.ReadingPanel
private val GoalDeep = AuroraPalette.Inset
private val GoalGold = AuroraPalette.Lime
private val GoalSoftText = AuroraPalette.Text
private val GoalGreen = AuroraPalette.PaleLime

class ShoppingGoalActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                ShoppingGoalScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun ShoppingGoalScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var goals by remember { mutableStateOf(LocalShoppingGoalsStore.goals(context)) }
    var titleInput by remember { mutableStateOf("") }
    var budgetInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ShoppingGoalsDemoCatalog.categories.first()) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val matchedOffers = ShoppingGoalsOps.matchOffers(goals, ShoppingGoalsDemoCatalog.offers)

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
                        "هدف خرید (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoalGold
                    )
                    Text(
                        "هدف خرید و سقف بودجه فقط روی گوشی ذخیره می‌شوند.",
                        fontSize = 12.sp,
                        color = GoalSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = GoalGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GoalGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, GoalGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — هیچ داده‌ای به مغازه ارسال نمی‌شود. مقایسه بودجه فقط روی گوشی و با پیشنهادهای مصنوعی نمایشی انجام می‌شود.",
                    color = GoalGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoalDeep,
                    border = BorderStroke(1.dp, GoalGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = GoalCard),
                border = BorderStroke(1.dp, GoalGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ثبت هدف خرید جدید روی گوشی", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("عنوان هدف خرید") },
                        placeholder = { Text("مثلاً: سبد میوه یا کتاب") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = GoalGold,
                            unfocusedBorderColor = GoalSoftText.copy(alpha = 0.4f),
                            focusedLabelColor = GoalGold,
                            unfocusedLabelColor = GoalSoftText
                        )
                    )
                    OutlinedTextField(
                        value = budgetInput,
                        onValueChange = { budgetInput = it },
                        label = { Text("سقف بودجه (تومان)") },
                        placeholder = { Text("مثلاً: ۲۰۰٬۰۰۰") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = GoalGold,
                            unfocusedBorderColor = GoalSoftText.copy(alpha = 0.4f),
                            focusedLabelColor = GoalGold,
                            unfocusedLabelColor = GoalSoftText
                        )
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ShoppingGoalsDemoCatalog.categories) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoalGold,
                                    selectedLabelColor = GoalBg,
                                    labelColor = Color.White
                                )
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (LocalShoppingGoalsStore.addGoal(context, titleInput, selectedCategory, budgetInput)) {
                                goals = LocalShoppingGoalsStore.goals(context)
                                feedback = "هدف خرید فقط روی گوشی ذخیره شد: ${titleInput.trim()}"
                                titleInput = ""
                                budgetInput = ""
                            } else {
                                feedback = "لطفاً عنوان هدف و یک سقف بودجه عددی معتبر (بیش از صفر) وارد کنید."
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = GoalGold)
                    ) {
                        Text("ذخیره هدف روی گوشی", color = GoalBg, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Text(
                "هدف‌های خرید شما روی گوشی (${goals.size})",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            if (goals.isEmpty()) {
                Surface(shape = RoundedCornerShape(14.dp), color = GoalDeep, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "هنوز هدف خریدی ثبت نشده است.",
                        color = GoalSoftText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                goals.forEach { goal ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GoalDeep,
                        border = BorderStroke(1.dp, GoalGold.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(goal.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(
                                    "${goal.category} • سقف: ${ShoppingGoalsOps.formatToman(goal.maxBudgetToman)}",
                                    color = GoalGold,
                                    fontSize = 12.sp
                                )
                            }
                            TextButton(onClick = {
                                if (LocalShoppingGoalsStore.removeGoal(context, goal.id)) {
                                    goals = LocalShoppingGoalsStore.goals(context)
                                    feedback = "هدف خرید از روی گوشی حذف شد: ${goal.title}"
                                }
                            }) {
                                Text("حذف", color = Color(0xFFFFB4B4))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                "پیشنهادهای نمایشی نزدیک مطابق هدف شما (${matchedOffers.size} مورد نمایشی)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            if (matchedOffers.isEmpty()) {
                Surface(shape = RoundedCornerShape(14.dp), color = GoalDeep, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "پیشنهاد نمایشی هم‌دسته و داخل سقف بودجه فعلی پیدا نشد؛ می‌توانید سقف بودجه را تغییر دهید یا هدف جدیدی ثبت کنید.",
                        color = GoalSoftText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                matchedOffers.forEach { matched ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = GoalCard),
                        border = BorderStroke(1.dp, GoalGreen.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    matched.offer.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(shape = RoundedCornerShape(8.dp), color = GoalGold.copy(alpha = 0.22f)) {
                                    Text(
                                        GOAL_DEMO_LABEL,
                                        color = GoalGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text("${matched.offer.shopName} • ${matched.offer.distanceLabel}", fontSize = 12.sp, color = GoalSoftText)
                            Text(
                                "قیمت: ${ShoppingGoalsOps.formatToman(matched.offer.priceToman)}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoalGold
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GoalDeep,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "دلیل تطابق: ${matched.reason}",
                                    fontSize = 12.sp,
                                    color = GoalGreen,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

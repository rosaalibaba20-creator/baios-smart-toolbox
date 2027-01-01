package ir.baios.toolbox.deals

import ir.baios.toolbox.ui.AuroraPalette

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

private val DealsBg = AuroraPalette.Ink
private val DealsCard = AuroraPalette.ReadingPanel
private val DealsDeep = AuroraPalette.Inset
private val DealsGold = AuroraPalette.Lime
private val DealsSoftText = AuroraPalette.Text

class NeedsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                NeedsScreen(
                    context = this,
                    onBack = { finish() },
                    onOpenGroupBuy = {
                        startActivity(Intent(this, GroupBuyActivity::class.java))
                    }
                )
            }
        }
    }
}

@Composable
private fun NeedsScreen(
    context: android.content.Context,
    onBack: () -> Unit,
    onOpenGroupBuy: () -> Unit
) {
    var needs by remember { mutableStateOf(LocalDealsStore.needs(context)) }
    var acceptedQuoteIds by remember { mutableStateOf(LocalDealsStore.acceptedQuoteIds(context)) }
    var titleInput by remember { mutableStateOf("") }
    var budgetInput by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(DealsDemoCatalog.needCategories.first()) }
    var feedback by remember { mutableStateOf<String?>(null) }

    var pendingAccept by remember { mutableStateOf<DemoShopQuote?>(null) }
    var pendingRevoke by remember { mutableStateOf<DemoShopQuote?>(null) }
    var pendingDeleteNeed by remember { mutableStateOf<LocalNeed?>(null) }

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
                        "اعلام نیاز (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = DealsGold
                    )
                    Text(
                        "نیاز شما فقط روی همین گوشی ذخیره می‌شود و به هیچ مغازه‌ای ارسال نمی‌شود.",
                        fontSize = 12.sp,
                        color = DealsSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = DealsGold, fontSize = 15.sp)
                }
            }

            DealsDemoBanner(
                text = "نمایشی — بدون پرداخت، بدون ارسال داده به مغازه و بدون داده واقعی. قبول هر پیشنهاد فقط با تأیید لمسی و به‌صورت محلی روی گوشی ثبت می‌شود."
            )

            feedback?.let { message ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DealsDeep,
                    border = BorderStroke(1.dp, DealsGold.copy(alpha = 0.5f)),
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

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = DealsCard),
                border = BorderStroke(1.dp, DealsGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ثبت نیاز جدید روی گوشی", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("چه چیزی لازم دارید؟") },
                        placeholder = { Text("مثلاً: برنج ۵ کیلویی یا دفتر خط‌دار") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = DealsGold,
                            unfocusedBorderColor = DealsSoftText.copy(alpha = 0.4f),
                            focusedLabelColor = DealsGold,
                            unfocusedLabelColor = DealsSoftText
                        )
                    )
                    OutlinedTextField(
                        value = budgetInput,
                        onValueChange = { budgetInput = it },
                        label = { Text("توضیح یا سقف بودجه (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = DealsGold,
                            unfocusedBorderColor = DealsSoftText.copy(alpha = 0.4f),
                            focusedLabelColor = DealsGold,
                            unfocusedLabelColor = DealsSoftText
                        )
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DealsDemoCatalog.needCategories) { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = { selectedCategory = category },
                                label = { Text(category) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DealsGold,
                                    selectedLabelColor = DealsBg,
                                    labelColor = Color.White
                                )
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (LocalDealsStore.addNeed(context, titleInput, selectedCategory, budgetInput)) {
                                needs = LocalDealsStore.needs(context)
                                feedback = "نیاز شما فقط روی همین گوشی ذخیره شد: ${titleInput.trim()}"
                                titleInput = ""
                                budgetInput = ""
                            } else {
                                feedback = "لطفاً عنوان نیاز را وارد کنید."
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DealsGold)
                    ) {
                        Text("ذخیره نیاز فقط روی گوشی", color = DealsBg, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenGroupBuy,
                border = BorderStroke(1.dp, DealsGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("باز کردن صفحه خرید گروهی (نمایشی)", color = DealsGold)
            }

            Text(
                "نیازهای ثبت‌شده روی گوشی (${needs.size})",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            if (needs.isEmpty()) {
                DealsEmptyBox("هنوز نیازی ثبت نکرده‌اید. نیازهای شما صرفاً روی همین دستگاه نگهداری می‌شوند.")
            } else {
                needs.forEach { need ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = DealsDeep),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(need.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("دسته: ${need.category}", color = DealsGold, fontSize = 12.sp)
                                if (need.budgetNote.isNotBlank()) {
                                    Text("توضیح: ${need.budgetNote}", color = DealsSoftText, fontSize = 12.sp)
                                }
                                Text("ذخیره محلی — به مغازه‌ای ارسال نشده است.", color = DealsSoftText, fontSize = 11.sp)
                            }
                            TextButton(onClick = { pendingDeleteNeed = need }) {
                                Text("حذف", color = Color(0xFFFFB4B4))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                "پیشنهادهای نمایشی مغازه‌ها (${DealsDemoCatalog.quotes.size} مورد نمایشی)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            DealsDemoCatalog.quotes.forEach { quote ->
                val accepted = quote.id in acceptedQuoteIds
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = DealsCard),
                    border = BorderStroke(
                        1.dp,
                        if (accepted) DealsGold else Color.White.copy(alpha = 0.12f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                quote.title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            DealsDemoTag()
                        }
                        Text("${quote.shopName} • ${quote.category}", fontSize = 12.sp, color = DealsSoftText)
                        Text("قیمت: ${quote.priceLabel}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = DealsGold)
                        Text("تاریخ پایان: ${quote.expiresAt}", fontSize = 12.sp, color = Color(0xFFFFE082))
                        Text("شرایط: ${quote.terms}", fontSize = 12.sp, color = DealsSoftText)
                        if (accepted) {
                            Text(
                                "وضعیت: پذیرش نمایشی روی همین گوشی ثبت شده (بدون پرداخت).",
                                fontSize = 12.sp,
                                color = Color(0xFFE5FFA4),
                                fontWeight = FontWeight.Medium
                            )
                            OutlinedButton(
                                onClick = { pendingRevoke = quote },
                                border = BorderStroke(1.dp, Color(0xFFE57373)),
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("لغو پذیرش نمایشی", color = Color(0xFFFFB4B4))
                            }
                        } else {
                            Button(
                                onClick = { pendingAccept = quote },
                                colors = ButtonDefaults.buttonColors(containerColor = DealsGold),
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("قبول نمایشی پیشنهاد", color = DealsBg)
                            }
                        }
                    }
                }
            }
        }
    }

    pendingAccept?.let { quote ->
        AlertDialog(
            onDismissRequest = { pendingAccept = null },
            title = { Text("تأیید لمسی قبول پیشنهاد (نمایشی)") },
            text = {
                Text(
                    "آیا «${quote.title}» با قیمت ${quote.priceLabel} و تاریخ پایان ${quote.expiresAt} به‌صورت نمایشی روی گوشی ثبت شود؟\n\n" +
                        "هیچ پرداختی انجام نمی‌شود و هیچ داده‌ای به مغازه ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalDealsStore.acceptQuote(context, quote.id)
                        acceptedQuoteIds = LocalDealsStore.acceptedQuoteIds(context)
                        feedback = "پیشنهاد نمایشی با تأیید لمسی روی گوشی ثبت شد: ${quote.title} (بدون پرداخت و بدون ارسال به مغازه)."
                        pendingAccept = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DealsGold)
                ) {
                    Text("تأیید لمسی (نمایشی)", color = DealsBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAccept = null }) { Text("انصراف") }
            }
        )
    }

    pendingRevoke?.let { quote ->
        AlertDialog(
            onDismissRequest = { pendingRevoke = null },
            title = { Text("لغو پذیرش نمایشی") },
            text = { Text("آیا پذیرش نمایشی «${quote.title}» از روی همین گوشی لغو شود؟") },
            confirmButton = {
                Button(
                    onClick = {
                        LocalDealsStore.revokeQuote(context, quote.id)
                        acceptedQuoteIds = LocalDealsStore.acceptedQuoteIds(context)
                        feedback = "پذیرش نمایشی لغو شد: ${quote.title}"
                        pendingRevoke = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                ) {
                    Text("تأیید و لغو", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRevoke = null }) { Text("انصراف") }
            }
        )
    }

    pendingDeleteNeed?.let { need ->
        AlertDialog(
            onDismissRequest = { pendingDeleteNeed = null },
            title = { Text("حذف نیاز محلی") },
            text = { Text("آیا «${need.title}» از فهرست نیازهای همین گوشی حذف شود؟") },
            confirmButton = {
                Button(
                    onClick = {
                        LocalDealsStore.removeNeed(context, need.id)
                        needs = LocalDealsStore.needs(context)
                        feedback = "نیاز از روی گوشی حذف شد: ${need.title}"
                        pendingDeleteNeed = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                ) {
                    Text("تأیید و حذف", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteNeed = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
internal fun DealsDemoBanner(text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DealsGold.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, DealsGold.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            color = DealsGold,
            fontSize = 12.sp,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
internal fun DealsDemoTag() {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = DealsGold.copy(alpha = 0.22f)
    ) {
        Text(
            DEALS_DEMO_LABEL,
            color = DealsGold,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
internal fun DealsEmptyBox(text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DealsDeep,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text, color = DealsSoftText, fontSize = 13.sp, modifier = Modifier.padding(14.dp))
    }
}

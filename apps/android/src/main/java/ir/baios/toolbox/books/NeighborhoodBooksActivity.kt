package ir.baios.toolbox.books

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

private val BkBg = Color(0xFF0B3D2E)
private val BkCard = Color(0xFF114C3A)
private val BkDeep = Color(0xFF082E22)
private val BkGold = Color(0xFFC9A227)
private val BkSoftText = Color(0xFFD5E6DF)
private val BkWarn = Color(0xFFFFD180)
private val BkSaved = Color(0xFF9EE6B8)

/**
 * Local demo screen for «کتاب و امانت محله».
 * Shows synthetic neighbor books with topic, loan duration, and clear conditions.
 * Zero exact addresses, zero phone numbers, and zero data sent outside the device.
 * Borrow requests and favorites are saved strictly on-device with explicit touch confirmation.
 */
class NeighborhoodBooksActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                NeighborhoodBooksScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun NeighborhoodBooksScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var favoriteIds by remember { mutableStateOf(LocalNeighborhoodBooksStore.favoriteIds(context)) }
    var requestedIds by remember { mutableStateOf(LocalNeighborhoodBooksStore.requestedIds(context)) }
    var selectedTopic by remember { mutableStateOf(BOOKS_FILTER_ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var requestsOnly by remember { mutableStateOf(false) }

    var pendingFavSave by remember { mutableStateOf<NeighborhoodBook?>(null) }
    var pendingFavRemove by remember { mutableStateOf<NeighborhoodBook?>(null) }
    var pendingReqSave by remember { mutableStateOf<NeighborhoodBook?>(null) }
    var pendingReqCancel by remember { mutableStateOf<NeighborhoodBook?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val visibleBooks = remember(selectedTopic, favoritesOnly, requestsOnly, favoriteIds, requestedIds) {
        NeighborhoodBooksOps.filterBooks(
            books = NeighborhoodBooksDemoCatalog.books,
            selectedTopic = selectedTopic,
            favoritesOnly = favoritesOnly,
            requestsOnly = requestsOnly,
            favoriteIds = favoriteIds,
            requestedIds = requestedIds
        )
    }

    Surface(modifier = Modifier.fillMaxSize(), color = BkBg) {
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
                        "کتاب و امانت محله (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = BkGold
                    )
                    Text(
                        "کتاب‌های نمایشی همسایه‌ها با موضوع، مدت امانت و شرایط روشن.",
                        fontSize = 12.sp,
                        color = BkSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = BkGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = BkGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, BkGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — همه کتاب‌ها، مدت امانت و شرایط مصنوعی هستند و هیچ نشانی دقیق یا شماره تماسی نمایش داده نمی‌شود. درخواست امانت و علاقه‌مندی فقط با تأیید لمسی و روی همین گوشی ذخیره می‌شود.",
                    color = BkGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BkDeep,
                    border = BorderStroke(1.dp, BkGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "fav-filter") {
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        label = {
                            Text(
                                "علاقه‌مندی‌ها (${NeighborhoodBooksOps.toPersianDigits(favoriteIds.size.toString())})"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BkGold,
                            selectedLabelColor = BkBg,
                            labelColor = Color.White
                        )
                    )
                }
                item(key = "req-filter") {
                    FilterChip(
                        selected = requestsOnly,
                        onClick = { requestsOnly = !requestsOnly },
                        label = {
                            Text(
                                "درخواست‌های امانت (${NeighborhoodBooksOps.toPersianDigits(requestedIds.size.toString())})"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BkGold,
                            selectedLabelColor = BkBg,
                            labelColor = Color.White
                        )
                    )
                }
                items(NeighborhoodBooksDemoCatalog.filterTopics, key = { it }) { topic ->
                    FilterChip(
                        selected = selectedTopic == topic,
                        onClick = { selectedTopic = topic },
                        label = { Text(topic) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BkGold,
                            selectedLabelColor = BkBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            if (visibleBooks.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BkCard,
                    border = BorderStroke(1.dp, BkGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        when {
                            favoritesOnly && requestsOnly ->
                                "کتابی هم‌زمان در علاقه‌مندی‌ها و درخواست‌های امانت روی گوشی نیست."
                            favoritesOnly ->
                                "هنوز کتابی در علاقه‌مندی‌های روی گوشی ذخیره نکرده‌اید."
                            requestsOnly ->
                                "هنوز درخواست امانت محلی برای کتابی ثبت نکرده‌اید."
                            else ->
                                "در این موضوع کتاب نمایشی پیدا نشد."
                        },
                        color = BkSoftText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                visibleBooks.forEach { book ->
                    BookCard(
                        book = book,
                        isFavorite = book.id in favoriteIds,
                        isRequested = book.id in requestedIds,
                        onSaveFavorite = { pendingFavSave = book },
                        onRemoveFavorite = { pendingFavRemove = book },
                        onRequestBorrow = { pendingReqSave = book },
                        onCancelBorrow = { pendingReqCancel = book }
                    )
                }
            }

            Text(
                "درخواست‌های امانت: ${NeighborhoodBooksOps.toPersianDigits(requestedIds.size.toString())} • " +
                    "علاقه‌مندی‌ها: ${NeighborhoodBooksOps.toPersianDigits(favoriteIds.size.toString())} (فقط روی گوشی)",
                fontSize = 13.sp,
                color = BkSoftText
            )
        }
    }

    pendingReqSave?.let { book ->
        AlertDialog(
            onDismissRequest = { pendingReqSave = null },
            title = { Text("تأیید لمسی درخواست امانت (نمایشی)") },
            text = {
                Text(
                    "آیا درخواست امانت نمایشی برای کتاب «${book.title}» (${book.loanDurationLabel}) فقط روی همین گوشی ثبت شود؟\n\n" +
                        "هیچ نشانی دقیق، شماره تماس یا داده‌ای به همسایه ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborhoodBooksStore.requestBorrow(context, book.id)
                        requestedIds = LocalNeighborhoodBooksStore.requestedIds(context)
                        feedback = "درخواست امانت «${book.title}» با تأیید لمسی فقط روی گوشی ثبت شد (نمایشی)."
                        pendingReqSave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BkGold)
                ) {
                    Text("تأیید و ثبت روی گوشی", color = BkBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingReqSave = null }) { Text("انصراف") }
            }
        )
    }

    pendingReqCancel?.let { book ->
        AlertDialog(
            onDismissRequest = { pendingReqCancel = null },
            title = { Text("تأیید لمسی لغو درخواست امانت (نمایشی)") },
            text = {
                Text("آیا درخواست امانت محلی کتاب «${book.title}» از روی همین گوشی لغو شود؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborhoodBooksStore.cancelBorrow(context, book.id)
                        requestedIds = LocalNeighborhoodBooksStore.requestedIds(context)
                        feedback = "درخواست امانت نمایشی «${book.title}» لغو شد."
                        pendingReqCancel = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                ) {
                    Text("تأیید و لغو", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingReqCancel = null }) { Text("انصراف") }
            }
        )
    }

    pendingFavSave?.let { book ->
        AlertDialog(
            onDismissRequest = { pendingFavSave = null },
            title = { Text("تأیید لمسی ذخیره علاقه‌مندی (نمایشی)") },
            text = {
                Text(
                    "آیا کتاب نمایشی «${book.title}» فقط روی همین گوشی در علاقه‌مندی‌ها ذخیره شود؟\n\n" +
                        "هیچ داده‌ای به همسایه یا بیرون ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborhoodBooksStore.addFavorite(context, book.id)
                        favoriteIds = LocalNeighborhoodBooksStore.favoriteIds(context)
                        feedback = "«${book.title}» با تأیید لمسی در علاقه‌مندی‌های روی گوشی ذخیره شد (نمایشی)."
                        pendingFavSave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BkGold)
                ) {
                    Text("تأیید و ذخیره روی گوشی", color = BkBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingFavSave = null }) { Text("انصراف") }
            }
        )
    }

    pendingFavRemove?.let { book ->
        AlertDialog(
            onDismissRequest = { pendingFavRemove = null },
            title = { Text("تأیید لمسی حذف علاقه‌مندی (نمایشی)") },
            text = {
                Text("آیا «${book.title}» از علاقه‌مندی‌های روی همین گوشی حذف شود؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborhoodBooksStore.removeFavorite(context, book.id)
                        favoriteIds = LocalNeighborhoodBooksStore.favoriteIds(context)
                        feedback = "«${book.title}» از علاقه‌مندی‌های روی گوشی حذف شد."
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
private fun BookCard(
    book: NeighborhoodBook,
    isFavorite: Boolean,
    isRequested: Boolean,
    onSaveFavorite: () -> Unit,
    onRemoveFavorite: () -> Unit,
    onRequestBorrow: () -> Unit,
    onCancelBorrow: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = BkCard),
        border = BorderStroke(1.5.dp, BkGold.copy(alpha = if (isFavorite || isRequested) 0.9f else 0.4f)),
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
                        book.topic,
                        fontSize = 11.sp,
                        color = BkGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        book.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BkGold.copy(alpha = 0.22f)
                ) {
                    Text(
                        BOOKS_DEMO_LABEL,
                        color = BkGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BkDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("مدت امانت: ${book.loanDurationLabel}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("امانت‌دهنده: ${book.lenderLabel}", color = BkSoftText, fontSize = 12.sp)
                    Text(
                        "وضعیت: ${NeighborhoodBooksOps.availabilityLabel(book, isRequested)}",
                        color = when {
                            isRequested -> BkSaved
                            book.isAvailable -> BkGold
                            else -> BkWarn
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BkDeep,
                border = BorderStroke(1.dp, BkGold.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("شرایط روشن:", color = BkWarn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(book.conditions, color = BkSoftText, fontSize = 12.sp)
                }
            }

            if (isFavorite || isRequested) {
                val parts = buildList {
                    if (isRequested) add("درخواست امانت")
                    if (isFavorite) add("علاقه‌مندی")
                }.joinToString(" و ")
                Text(
                    "ثبت‌شده در $parts محلی این گوشی (بدون ارسال داده).",
                    fontSize = 12.sp,
                    color = BkSaved,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when {
                    isRequested -> {
                        OutlinedButton(
                            onClick = onCancelBorrow,
                            border = BorderStroke(1.dp, Color(0xFFE57373)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("لغو امانت", color = Color(0xFFFFB4B4), fontSize = 12.sp)
                        }
                    }
                    !book.isAvailable -> {
                        OutlinedButton(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("در حال امانت", color = BkWarn, fontSize = 12.sp)
                        }
                    }
                    else -> {
                        Button(
                            onClick = onRequestBorrow,
                            colors = ButtonDefaults.buttonColors(containerColor = BkGold),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("درخواست امانت", color = BkBg, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }
                    }
                }

                if (isFavorite) {
                    OutlinedButton(
                        onClick = onRemoveFavorite,
                        border = BorderStroke(1.dp, BkSaved.copy(alpha = 0.8f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("حذف علاقه‌مندی", color = BkSaved, fontSize = 12.sp)
                    }
                } else {
                    OutlinedButton(
                        onClick = onSaveFavorite,
                        border = BorderStroke(1.dp, BkGold.copy(alpha = 0.7f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("علاقه‌مندی", color = BkGold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

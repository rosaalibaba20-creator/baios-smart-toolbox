package ir.baios.toolbox.todayoffer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.rooms.AppRoom

/**
 * کارت «پیشنهاد امروز محله».
 * در صفحه خانه نمایش داده می‌شود و پیشنهادهای نمونه محله را بر اساس انتخاب شخصی یا کسب‌وکار جدا می‌کند.
 * داده‌ها کاملاً محلی و نمایشی هستند و هیچ پیام یا پرداخت واقعی وجود ندارد.
 */
@Composable
fun NeighborhoodTodayOfferCard(
    currentRoom: AppRoom,
    modifier: Modifier = Modifier,
    onNavigateToRoom: ((AppRoom) -> Unit)? = null
) {
    val context = LocalContext.current
    var selectedRoom by remember(currentRoom) { mutableStateOf(currentRoom) }
    var savedIds by remember { mutableStateOf(NeighborhoodTodayOfferStore.loadSavedIds(context)) }
    var selectedOfferForDetail by remember { mutableStateOf<NeighborhoodTodayOffer?>(null) }

    val offers = remember(selectedRoom) {
        NeighborhoodTodayOfferCatalog.offersFor(selectedRoom)
    }

    fun handleToggleSave(offerId: String) {
        val next = NeighborhoodTodayOfferStore.toggle(savedIds, offerId)
        savedIds = next
        NeighborhoodTodayOfferStore.saveSavedIds(context, next)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navaGlass(22)
            .padding(16.dp)
            .testTag("today-neighborhood-offer-card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ۱. ردیف عنوان کارت، آیکون و نشان «نمایشی»
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Nava.PrimaryContainer.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🏘️", fontSize = 16.sp)
                }
                Column {
                    Text(
                        "پیشنهاد امروز محله",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.OnSurface,
                        modifier = Modifier.testTag("today-offer-title")
                    )
                    Text(
                        if (selectedRoom == AppRoom.LIFE) "فرصت‌های منتخب همسایگی در محله"
                        else "پیشنهادهای راسته و همکاری تجاری محله",
                        fontSize = 11.sp,
                        color = Nava.OnSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Nava.PrimaryContainer.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Nava.PrimaryContainer.copy(alpha = 0.35f))
            ) {
                Text(
                    NeighborhoodTodayOfferCatalog.DEMO_LABEL,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Nava.Primary,
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("today-offer-demo-badge")
                )
            }
        }

        // ۲. انتخابگر تفکیک شخصی یا کسب‌وکار (Tabs / Segmented Selector)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
                .padding(3.dp)
                .testTag("today-offer-room-selector"),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val rooms = listOf(AppRoom.LIFE to "🌿 شخصی", AppRoom.BUSINESS to "💼 کسب‌وکار")
            rooms.forEach { (room, label) ->
                val isSelected = selectedRoom == room
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) Nava.PrimaryContainer else Color.Transparent
                        )
                        .semantics {
                            contentDescription = label
                            role = Role.Tab
                            selected = isSelected
                        }
                        .clickable {
                            selectedRoom = room
                            onNavigateToRoom?.invoke(room)
                        }
                        .testTag("today-offer-tab-${room.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Nava.OnPrimaryContainer else Nava.OnSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // ۳. فهرست پیشنهادهای تفکیک‌شده
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("today-offer-list"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            offers.forEach { offer ->
                val isSaved = offer.id in savedIds
                TodayOfferItem(
                    offer = offer,
                    isSaved = isSaved,
                    onToggleSave = { handleToggleSave(offer.id) },
                    onClick = { selectedOfferForDetail = offer }
                )
            }
        }

        // ۴. زیرنویس شفاف عدم وجود پیام یا پرداخت واقعی
        Text(
            NeighborhoodTodayOfferCatalog.DEMO_DISCLAIMER,
            fontSize = 10.sp,
            color = Nava.OnSurfaceVariant.copy(alpha = 0.85f),
            lineHeight = 15.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
                .testTag("today-offer-disclaimer")
        )
    }

    // دیالوگ نمایش جزئیات پیشنهاد
    if (selectedOfferForDetail != null) {
        val offer = selectedOfferForDetail!!
        val isSaved = offer.id in savedIds
        AlertDialog(
            onDismissRequest = { selectedOfferForDetail = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(offer.emoji, fontSize = 20.sp)
                    Text(offer.title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "مغازه/منبع: ${offer.shopName}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Nava.OnSurface
                    )
                    Text(
                        "امتیاز و شرایط: ${offer.benefit} • ${offer.condition}",
                        fontSize = 12.sp,
                        color = Nava.Primary
                    )
                    Text(
                        offer.details,
                        fontSize = 12.sp,
                        color = Nava.OnSurfaceVariant,
                        lineHeight = 18.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Nava.SurfaceContainer.copy(alpha = 0.6f)
                    ) {
                        Text(
                            "💡 این پیشنهاد کاملاً نمایشی است و روی همین گوشی قرار دارد. هیچ پیامک، تماس، سفارش یا پرداخت واقعی ساخته نمی‌شود.",
                            fontSize = 11.sp,
                            color = Nava.OnSurfaceVariant,
                            modifier = Modifier.padding(8.dp),
                            lineHeight = 16.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        handleToggleSave(offer.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSaved) Nava.SurfaceHigh else Nava.PrimaryContainer
                    )
                ) {
                    Text(
                        if (isSaved) "✓ نشان‌شده در گوشی" else "⭐ نشان کردن پیشنهاد",
                        color = if (isSaved) Nava.OnSurface else Nava.OnPrimaryContainer,
                        fontSize = 12.sp
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedOfferForDetail = null }) {
                    Text("بستن")
                }
            }
        )
    }
}

@Composable
private fun TodayOfferItem(
    offer: NeighborhoodTodayOffer,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Nava.SurfaceContainer.copy(alpha = 0.40f))
            .clickable { onClick() }
            .padding(10.dp)
            .testTag("today-offer-item-${offer.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Nava.PrimaryContainer.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(offer.emoji, fontSize = 18.sp)
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    offer.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Nava.OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    offer.shopName,
                    fontSize = 11.sp,
                    color = Nava.OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text("•", fontSize = 10.sp, color = Nava.OnSurfaceVariant)
                Text(
                    offer.benefit,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Nava.Primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                offer.condition,
                fontSize = 10.sp,
                color = Nava.OnSurfaceVariant.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // دکمه نشان‌کردن روی گوشی
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(
                    if (isSaved) Nava.PrimaryContainer.copy(alpha = 0.25f)
                    else Nava.SurfaceLowest.copy(alpha = 0.50f)
                )
                .clickable { onToggleSave() }
                .testTag("today-offer-save-${offer.id}"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (isSaved) "★" else "☆",
                fontSize = 15.sp,
                color = if (isSaved) Nava.Primary else Nava.OnSurfaceVariant
            )
        }
    }
}

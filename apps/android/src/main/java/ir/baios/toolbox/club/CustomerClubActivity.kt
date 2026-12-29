package ir.baios.toolbox.club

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.ui.AuroraPalette

private val ClubCard = AuroraPalette.ReadingPanel
private val ClubInset = AuroraPalette.Inset
private val ClubAccent = AuroraPalette.Lime
private val ClubText = AuroraPalette.Text
private val ClubMuted = AuroraPalette.Muted
private val ClubSoft = AuroraPalette.PaleLime
private val ClubWarn = Color(0xFFFFD180)
private val ClubDanger = Color(0xFFFFB4B4)

/**
 * Local-only screen for «باشگاه مشتریان».
 * - LIFE room: customer views demo memberships, points, and demo offers.
 * - BUSINESS room: shop owner manages demo members, points, and demo offers.
 * - Zero real customer data, zero messages, zero calls, zero payments,
 *   zero shop connections, zero server uploads.
 */
class CustomerClubActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val initialRoom = intent?.getStringExtra(EXTRA_ROOM_ID)?.let { AppRoom.fromId(it) } ?: AppRoom.LIFE
        setContent {
            GlassScreen {
                CustomerClubScreen(initialRoom = initialRoom, onBack = { finish() })
            }
        }
    }

    companion object {
        const val EXTRA_ROOM_ID = "ir.baios.toolbox.extra.CLUB_ROOM_ID"
    }
}

@Composable
private fun CustomerClubScreen(initialRoom: AppRoom, onBack: () -> Unit) {
    val context = LocalContext.current
    var room by remember { mutableStateOf(initialRoom) }
    var members by remember(room) { mutableStateOf(LocalCustomerClubStore.loadMembers(context, room)) }
    var offers by remember(room) { mutableStateOf(LocalCustomerClubStore.loadOffers(context, room)) }
    var feedback by remember { mutableStateOf<String?>(null) }

    // Dialog states for shop-owner CRUD and touch confirmations.
    var memberDialogOpen by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<ClubMembership?>(null) }
    var pendingDeleteMember by remember { mutableStateOf<ClubMembership?>(null) }
    var pendingAdjustPoints by remember { mutableStateOf<Pair<ClubMembership, Int>?>(null) }

    var offerDialogOpen by remember { mutableStateOf(false) }
    var pendingDeleteOffer by remember { mutableStateOf<ClubOffer?>(null) }

    val totalPoints = remember(members) { members.sumOf { it.points } }
    val activeOfferCount = remember(offers) { offers.count { it.active } }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "باشگاه مشتریان",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = ClubText
                    )
                    Text(
                        if (room == AppRoom.LIFE) "نمای مشتری · عضویت، امتیاز و پیشنهاد نمایشی"
                        else "نمای صاحب مغازه · مدیریت نمایشی عضو، امتیاز و پیشنهاد",
                        fontSize = 12.sp,
                        color = ClubMuted
                    )
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = ClubSoft) }
            }

            // Room switcher keeps personal customer view & business shop view strictly separate.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppRoom.entries.forEach { target ->
                    FilterChip(
                        selected = room == target,
                        onClick = {
                            room = target
                            feedback = null
                        },
                        label = {
                            Text(
                                if (target == AppRoom.LIFE) "اتاق زندگی (مشتری)" else "اتاق کسب‌وکار (مغازه)",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ClubAccent,
                            selectedLabelColor = AuroraPalette.OnLime,
                            containerColor = ClubCard,
                            labelColor = ClubText
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Honest local-only demo notice.
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = ClubCard),
                border = BorderStroke(1.dp, ClubWarn.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("فقط محلی و نمایشی", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ClubWarn)
                    Text(
                        "همه نمونه‌ها برچسب روشن «نمایشی» دارند. هیچ داده واقعی مشتری، عضویت واقعی، پیام، تماس، پرداخت، اتصال به مغازه یا ارسال به سرور وجود ندارد.",
                        fontSize = 12.sp,
                        color = ClubText,
                        lineHeight = 20.sp
                    )
                }
            }

            // Summary card.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClubStatBox(
                    if (room == AppRoom.LIFE) "عضویت نمایشی" else "اعضای نمایشی",
                    CustomerClubOps.numberFa(members.size),
                    Modifier.weight(1f)
                )
                ClubStatBox(
                    "مجموع امتیاز",
                    CustomerClubOps.numberFa(totalPoints),
                    Modifier.weight(1f)
                )
                ClubStatBox(
                    "پیشنهاد فعال",
                    CustomerClubOps.numberFa(activeOfferCount),
                    Modifier.weight(1f)
                )
            }

            feedback?.let {
                Text(it, fontSize = 12.sp, color = ClubSoft)
            }

            // Memberships / Members section.
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (room == AppRoom.LIFE) "عضویت‌ها و امتیازهای من (نمایشی)" else "اعضای نمایشی باشگاه",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = ClubSoft,
                    modifier = Modifier.weight(1f)
                )
                if (room == AppRoom.BUSINESS) {
                    Button(
                        onClick = { editingMember = null; memberDialogOpen = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ClubAccent,
                            contentColor = AuroraPalette.OnLime
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("افزودن عضو", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (members.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ClubCard),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "هنوز عضوی ثبت نشده است.",
                        fontSize = 13.sp,
                        color = ClubMuted,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                members.forEach { m ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = ClubCard),
                        border = BorderStroke(1.dp, AuroraPalette.Rim),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(m.labelFa, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ClubText)
                                DemoBadge()
                            }
                            Text(
                                "کد: ${m.code} · امتیاز: ${CustomerClubOps.numberFa(m.points)} · سطح: ${m.tierFa}",
                                fontSize = 13.sp,
                                color = ClubSoft
                            )
                            if (m.noteFa.isNotBlank()) {
                                Text(m.noteFa, fontSize = 12.sp, color = ClubMuted)
                            }
                            if (room == AppRoom.BUSINESS) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(onClick = { pendingAdjustPoints = m to 10 }) {
                                        Text("+۱۰ امتیاز", color = ClubSoft)
                                    }
                                    OutlinedButton(onClick = { pendingAdjustPoints = m to -10 }) {
                                        Text("−۱۰", color = ClubText)
                                    }
                                    TextButton(onClick = { editingMember = m; memberDialogOpen = true }) {
                                        Text("ویرایش", color = ClubSoft)
                                    }
                                    TextButton(onClick = { pendingDeleteMember = m }) {
                                        Text("حذف", color = ClubDanger)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Offers section.
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "پیشنهادهای نمایشی باشگاه",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = ClubSoft,
                    modifier = Modifier.weight(1f)
                )
                if (room == AppRoom.BUSINESS) {
                    Button(
                        onClick = { offerDialogOpen = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ClubAccent,
                            contentColor = AuroraPalette.OnLime
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("افزودن پیشنهاد", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (offers.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ClubCard),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "هنوز پیشنهادی ثبت نشده است.",
                        fontSize = 13.sp,
                        color = ClubMuted,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                offers.forEach { o ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = ClubCard),
                        border = BorderStroke(
                            1.dp,
                            if (o.active) ClubAccent.copy(alpha = 0.4f) else AuroraPalette.Rim
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(o.titleFa, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ClubText)
                                DemoBadge()
                            }
                            Text(o.shopOrConditionFa, fontSize = 12.sp, color = ClubMuted)
                            Text(
                                "امتیاز لازم: ${CustomerClubOps.numberFa(o.requiredPoints)} · ${if (o.active) "فعال" else "غیرفعال"}",
                                fontSize = 12.sp,
                                color = ClubSoft
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (room == AppRoom.LIFE) {
                                    OutlinedButton(onClick = {
                                        val (next, _) = CustomerClubOps.toggleOfferFavorite(offers, room, o.id)
                                        offers = next
                                        LocalCustomerClubStore.saveOffers(context, room, next)
                                        feedback = if (!o.favorite) "پیشنهاد نمایشی در علاقه‌مندی‌های گوشی ذخیره شد." else "از علاقه‌مندی‌ها برداشته شد."
                                    }) {
                                        Text(if (o.favorite) "علاقه‌مندی ✓" else "علاقه‌مندی", color = ClubSoft)
                                    }
                                } else {
                                    OutlinedButton(onClick = {
                                        val (next, _) = CustomerClubOps.toggleOfferActive(offers, room, o.id)
                                        offers = next
                                        LocalCustomerClubStore.saveOffers(context, room, next)
                                        feedback = "وضعیت نمایشی پیشنهاد به‌روز شد."
                                    }) {
                                        Text(if (o.active) "غیرفعال کردن" else "فعال کردن", color = ClubSoft)
                                    }
                                    TextButton(onClick = { pendingDeleteOffer = o }) {
                                        Text("حذف", color = ClubDanger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (memberDialogOpen) {
        MemberEditDialog(
            initial = editingMember,
            onDismiss = { memberDialogOpen = false; editingMember = null },
            onConfirm = { label, code, pts, note ->
                val cur = editingMember
                if (cur == null) {
                    val (updated, created) = CustomerClubOps.addMember(members, room, label, code, pts, note)
                    if (created != null) {
                        members = updated
                        LocalCustomerClubStore.saveMembers(context, room, updated)
                        feedback = "عضو نمایشی «${created.labelFa}» روی گوشی ثبت شد."
                        memberDialogOpen = false
                    } else {
                        feedback = "عنوان و امتیاز معتبر (۰ تا ۱۰۰٬۰۰۰) وارد کنید."
                    }
                } else {
                    val (updated, changed) = CustomerClubOps.updateMember(members, room, cur.id, label, code, pts, note)
                    if (changed) {
                        members = updated
                        LocalCustomerClubStore.saveMembers(context, room, updated)
                        feedback = "عضو نمایشی ویرایش شد."
                        memberDialogOpen = false
                        editingMember = null
                    } else {
                        feedback = "عنوان و امتیاز معتبر (۰ تا ۱۰۰٬۰۰۰) وارد کنید."
                    }
                }
            }
        )
    }

    if (offerDialogOpen) {
        OfferAddDialog(
            onDismiss = { offerDialogOpen = false },
            onConfirm = { title, cond, req ->
                val (updated, created) = CustomerClubOps.addOffer(offers, room, title, cond, req)
                if (created != null) {
                    offers = updated
                    LocalCustomerClubStore.saveOffers(context, room, updated)
                    feedback = "پیشنهاد نمایشی «${created.titleFa}» روی گوشی ثبت شد."
                    offerDialogOpen = false
                } else {
                    feedback = "عنوان و امتیاز معتبر وارد کنید."
                }
            }
        )
    }

    pendingAdjustPoints?.let { (m, delta) ->
        AlertDialog(
            onDismissRequest = { pendingAdjustPoints = null },
            title = { Text("تأیید تغییر امتیاز (نمایشی)") },
            text = {
                Text("آیا امتیاز نمایشی «${m.labelFa}» به اندازه ${CustomerClubOps.numberFa(delta)} تغییر کند؟")
            },
            confirmButton = {
                TextButton(onClick = {
                    val (updated, changed) = CustomerClubOps.adjustPoints(members, room, m.id, delta)
                    if (changed) {
                        members = updated
                        LocalCustomerClubStore.saveMembers(context, room, updated)
                        feedback = "امتیاز نمایشی «${m.labelFa}» به‌روز شد."
                    }
                    pendingAdjustPoints = null
                }) { Text("تأیید") }
            },
            dismissButton = {
                TextButton(onClick = { pendingAdjustPoints = null }) { Text("انصراف") }
            }
        )
    }

    pendingDeleteMember?.let { m ->
        AlertDialog(
            onDismissRequest = { pendingDeleteMember = null },
            title = { Text("حذف عضو نمایشی") },
            text = { Text("آیا «${m.labelFa}» از فهرست نمایشی کسب‌وکار حذف شود؟") },
            confirmButton = {
                TextButton(onClick = {
                    val (updated, changed) = CustomerClubOps.removeMember(members, room, m.id)
                    if (changed) {
                        members = updated
                        LocalCustomerClubStore.saveMembers(context, room, updated)
                        feedback = "عضو نمایشی حذف شد."
                    }
                    pendingDeleteMember = null
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMember = null }) { Text("انصراف") }
            }
        )
    }

    pendingDeleteOffer?.let { o ->
        AlertDialog(
            onDismissRequest = { pendingDeleteOffer = null },
            title = { Text("حذف پیشنهاد نمایشی") },
            text = { Text("آیا پیشنهاد «${o.titleFa}» حذف شود؟") },
            confirmButton = {
                TextButton(onClick = {
                    val (updated, changed) = CustomerClubOps.removeOffer(offers, room, o.id)
                    if (changed) {
                        offers = updated
                        LocalCustomerClubStore.saveOffers(context, room, updated)
                        feedback = "پیشنهاد نمایشی حذف شد."
                    }
                    pendingDeleteOffer = null
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteOffer = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun DemoBadge() {
    Surface(shape = RoundedCornerShape(99.dp), color = ClubWarn.copy(alpha = 0.22f)) {
        Text(
            "نمایشی",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = ClubWarn,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun ClubStatBox(title: String, value: String, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(16.dp), color = ClubInset, modifier = modifier) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontSize = 10.sp, color = ClubMuted)
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ClubSoft)
        }
    }
}

@Composable
private fun MemberEditDialog(
    initial: ClubMembership?,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String) -> Unit
) {
    var label by remember { mutableStateOf(initial?.labelFa.orEmpty()) }
    var code by remember { mutableStateOf(initial?.code ?: "DEMO-") }
    var points by remember { mutableStateOf(initial?.points?.toString() ?: "0") }
    var note by remember { mutableStateOf(initial?.noteFa.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "افزودن عضو نمایشی" else "ویرایش عضو نمایشی") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("نام نمایشی") }, singleLine = true)
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("کد نمایشی") }, singleLine = true)
                OutlinedTextField(
                    value = points,
                    onValueChange = { points = it },
                    label = { Text("امتیاز") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("یادداشت کوتاه") })
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(label, code, points, note) }) { Text("ذخیره") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun OfferAddDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var cond by remember { mutableStateOf("") }
    var req by remember { mutableStateOf("50") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("افزودن پیشنهاد نمایشی") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان پیشنهاد") }, singleLine = true)
                OutlinedTextField(value = cond, onValueChange = { cond = it }, label = { Text("شرایط نمایشی") })
                OutlinedTextField(
                    value = req,
                    onValueChange = { req = it },
                    label = { Text("امتیاز لازم") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(title, cond, req) }) { Text("ذخیره") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

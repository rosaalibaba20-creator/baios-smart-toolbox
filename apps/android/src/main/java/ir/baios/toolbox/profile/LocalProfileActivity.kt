package ir.baios.toolbox.profile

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.LocalRoomStateStore

/**
 * Local-only profile screen.
 * No real login/signup, no password, no OTP/SMS, no server upload.
 */
class LocalProfileActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val roomState = LocalRoomStateStore.load(this)
        val initialRoom = AppRoom.fromId(intent.getStringExtra(EXTRA_ROOM_ID) ?: roomState.activeRoom.id)
            .let { if (it == AppRoom.BUSINESS && !roomState.businessActivated) AppRoom.LIFE else it }
        setContent {
            GlassScreen {
                LocalProfileScreen(
                    initialRoom = initialRoom,
                    businessActivated = roomState.businessActivated,
                    onBack = { finish() }
                )
            }
        }
    }

    companion object {
        const val EXTRA_ROOM_ID = "ir.baios.toolbox.extra.PROFILE_ROOM_ID"
    }
}

@Composable
private fun LocalProfileScreen(
    initialRoom: AppRoom,
    businessActivated: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val store = remember(context) { LocalProfileStore.fromContext(context) }
    var activeRoom by remember { mutableStateOf(initialRoom) }
    var savedProfile by remember(activeRoom) { mutableStateOf(store.load(activeRoom)) }
    var name by remember(activeRoom) { mutableStateOf(savedProfile.displayName) }
    var city by remember(activeRoom) { mutableStateOf(savedProfile.cityOrArea) }
    var bio by remember(activeRoom) { mutableStateOf(savedProfile.bio) }
    var feedback by remember { mutableStateOf<String?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("پروفایل", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                    Text(
                        "وضعیت: ${LocalProfileOps.HONEST_STATUS_FA} — فقط روی گوشی ذخیره می‌شود.",
                        fontSize = 13.sp,
                        color = Nava.OnSurfaceVariant
                    )
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
            }

            if (businessActivated) {
                Row(
                    Modifier.fillMaxWidth().navaGlass(20).padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(AppRoom.LIFE, AppRoom.BUSINESS).forEach { room ->
                        val selected = activeRoom == room
                        Row(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) Nava.PrimaryContainer
                                    else Nava.SurfaceContainer.copy(alpha = 0.45f)
                                )
                                .clickable {
                                    activeRoom = room
                                    feedback = null
                                }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                room.titleFa,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Nava.OnPrimaryContainer else Nava.OnSurface
                            )
                        }
                    }
                }
            }

            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "مشخصات محلی فضای ${activeRoom.titleFa}",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.Primary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "نمایشی",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.PrimaryContainer
                    )
                }

                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Nava.OnSurface,
                    unfocusedTextColor = Nava.OnSurface,
                    focusedBorderColor = Nava.Primary,
                    unfocusedBorderColor = Nava.OutlineVariant,
                    focusedLabelColor = Nava.Primary,
                    unfocusedLabelColor = Nava.OnSurfaceVariant,
                    cursorColor = Nava.Primary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= LocalProfileOps.MAX_NAME_LENGTH) name = it },
                    label = { Text("نام نمایشی (روی گوشی)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { if (it.length <= LocalProfileOps.MAX_CITY_LENGTH) city = it },
                    label = { Text("شهر یا محله (اختیاری)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= LocalProfileOps.MAX_BIO_LENGTH) bio = it },
                    label = { Text("یادداشت کوتاه درباره این فضا (اختیاری)") },
                    maxLines = 3,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            val updated = store.save(
                                LocalProfileOps.build(activeRoom, name, city, bio)
                            )
                            savedProfile = updated
                            name = updated.displayName
                            city = updated.cityOrArea
                            bio = updated.bio
                            feedback = "پروفایل محلی فضای ${activeRoom.titleFa} روی گوشی ذخیره شد."
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Nava.PrimaryContainer,
                            contentColor = Nava.OnPrimaryContainer
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ذخیره روی گوشی", fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = {
                            val cleared = store.clear(activeRoom)
                            savedProfile = cleared
                            name = ""
                            city = ""
                            bio = ""
                            feedback = "پروفایل محلی فضای ${activeRoom.titleFa} پاک شد."
                        }
                    ) {
                        Text("پاک‌کردن", color = Nava.Secondary)
                    }
                }
            }

            // Honest summary of what is saved locally.
            if (savedProfile.hasContent) {
                Column(
                    Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("خلاصه ذخیره‌شده روی گوشی", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                    if (savedProfile.displayName.isNotBlank()) {
                        Text("نام: ${savedProfile.displayName}", fontSize = 13.sp, color = Nava.OnSurface)
                    }
                    if (savedProfile.cityOrArea.isNotBlank()) {
                        Text("شهر/محله: ${savedProfile.cityOrArea}", fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                    }
                    if (savedProfile.bio.isNotBlank()) {
                        Text("توضیح: ${savedProfile.bio}", fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                    }
                }
            }

            // Honest "Soon / Demo" login & signup card.
            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "ورود و ثبت‌نام واقعی",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.OnSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        LocalProfileOps.AUTH_STATUS_FA,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.Primary
                    )
                }
                Text(
                    "در این نسخه هیچ ورود، ثبت‌نام، رمز عبور، پیامک تأیید، تماس، پرداخت یا ارسال داده به سرور وجود ندارد. اطلاعات بالا کاملاً محلی و جدا برای فضای شخصی و کسب‌وکار نگهداری می‌شوند.",
                    fontSize = 12.sp,
                    color = Nava.OnSurfaceVariant
                )
            }

            if (feedback != null) {
                Text(
                    feedback.orEmpty(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Nava.PrimaryContainer,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

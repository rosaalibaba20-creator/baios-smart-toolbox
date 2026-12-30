package ir.baios.toolbox.shortcuts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.nava.navaRaised

/**
 * بخش «میانبرهای صفحه خانه».
 * نمایش میانبرهای منتخب کاربر با چیدمان زیبا و بومی، بدون تغییر رنگ یا آیکون‌ها.
 */
@Composable
fun HomeShortcutsSection(
    shortcuts: List<HomeShortcut>,
    onOpenShortcut: (HomeShortcut) -> Unit,
    onManageClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home-shortcuts-section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "میانبرهای صفحه خانه",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Nava.OnSurface,
                modifier = Modifier.testTag("home-shortcuts-title")
            )
            Text(
                "مدیریت میانبرها ⚙️",
                fontSize = 13.sp,
                color = Nava.PrimaryContainer,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clickable { onManageClick() }
                    .testTag("manage-home-shortcuts-button")
            )
        }

        if (shortcuts.isEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .navaGlass(20)
                    .clickable { onManageClick() }
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "هنوز میانبری انتخاب نشده است؛ برای افزودن، مدیریت میانبرها را لمس کنید.",
                    fontSize = 13.sp,
                    color = Nava.OnSurfaceVariant
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                shortcuts.chunked(2).forEach { rowItems ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { shortcut ->
                            HomeShortcutCard(
                                shortcut = shortcut,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenShortcut(shortcut) }
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * کارت تکی هر میانبر روی صفحه خانه.
 */
@Composable
private fun HomeShortcutCard(
    shortcut: HomeShortcut,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(72.dp)
            .navaRaised(20)
            .semantics {
                contentDescription = shortcut.title
                role = Role.Button
            }
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("shortcut-card-${shortcut.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Nava.PrimaryContainer.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Text(shortcut.emoji, fontSize = 22.sp)
        }
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                shortcut.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Nava.OnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (shortcut.description.isNotBlank()) {
                Text(
                    shortcut.description,
                    fontSize = 11.sp,
                    color = Nava.OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * دیالوگ مدیریت و افزودن/حذف میانبرهای صفحه خانه.
 */
@Composable
fun HomeShortcutsDialog(
    selectedIds: List<String>,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = Nava.SurfaceContainer,
            title = {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "مدیریت میانبرهای صفحه خانه",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.OnSurface
                    )
                }
            },
            text = {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "قابلیت‌های پرکاربرد را برای دسترسی سریع به صفحه خانه اضافه یا حذف کنید. تنظیمات فقط روی همین گوشی ذخیره می‌شوند.",
                        fontSize = 12.sp,
                        color = Nava.OnSurfaceVariant,
                        lineHeight = 20.sp
                    )

                    Text(
                        "میانبرهای فعال: ${selectedIds.size} از ${HomeShortcutsModel.MAX_SHORTCUTS}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Nava.Primary
                    )

                    HomeShortcutsModel.ALL_CAPABILITIES.forEach { capability ->
                        val isSelected = capability.id in selectedIds
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Nava.SurfaceLowest.copy(alpha = 0.60f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Nava.PrimaryContainer.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(capability.emoji, fontSize = 18.sp)
                            }

                            Column(Modifier.weight(1f)) {
                                Text(
                                    capability.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Nava.OnSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    capability.description,
                                    fontSize = 10.sp,
                                    color = Nava.OnSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isSelected) {
                                TextButton(
                                    onClick = { onToggle(capability.id) },
                                    modifier = Modifier.testTag("remove-shortcut-${capability.id}")
                                ) {
                                    Text(
                                        "حذف",
                                        color = Color(0xFFEF4444),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                Button(
                                    onClick = { onToggle(capability.id) },
                                    enabled = selectedIds.size < HomeShortcutsModel.MAX_SHORTCUTS,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Nava.PrimaryContainer,
                                        contentColor = Nava.OnPrimaryContainer
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("add-shortcut-${capability.id}")
                                ) {
                                    Text(
                                        "افزودن",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Nava.PrimaryContainer,
                        contentColor = Nava.OnPrimaryContainer
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("close-shortcuts-dialog-button")
                ) {
                    Text("تأیید و بازگشت", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

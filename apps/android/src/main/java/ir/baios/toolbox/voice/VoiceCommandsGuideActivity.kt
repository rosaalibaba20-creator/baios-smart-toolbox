package ir.baios.toolbox.voice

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass

/**
 * Local searchable guide for all GREEN, YELLOW, and RED voice commands.
 * Yellow commands are preview + touch confirmation only.
 * Red commands are strictly blocked and never executed.
 * Zero SMS, calls, payments, shop connections, or server uploads.
 */
class VoiceCommandsGuideActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    VoiceCommandsGuideScreen(onBack = { finish() })
                }
            }
        }
    }
}

@Composable
private fun VoiceCommandsGuideScreen(onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var selectedRisk by remember { mutableStateOf<VoiceRisk?>(null) }
    var selectedEntry by remember { mutableStateOf<VoiceGuideEntry?>(null) }

    val allEntries = VoiceCommandsGuideCatalog.entries
    val (greenCount, yellowCount, redCount) = remember(allEntries) {
        VoiceCommandsGuideOps.counts(allEntries)
    }
    val visibleEntries = remember(selectedRisk, query) {
        VoiceCommandsGuideOps.filter(allEntries, selectedRisk, query)
    }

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
                    "راهنما و فهرست فرمان‌های صوتی",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Nava.OnSurface
                )
                Text(
                    "مرز هر فرمان سبز، زرد و قرمز به‌صورت شفاف و محلی.",
                    fontSize = 13.sp,
                    color = Nava.OnSurfaceVariant
                )
            }
            TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
        }

        Column(
            Modifier.fillMaxWidth().navaGlass(22).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "• سبز (${VoiceCommandsGuideOps.countFa(greenCount)}): اجرا روی گوشی با نمایش نتیجه.",
                fontSize = 12.sp,
                color = Nava.PrimaryContainer,
                fontWeight = FontWeight.Bold
            )
            Text(
                "• زرد (${VoiceCommandsGuideOps.countFa(yellowCount)}): فقط پیش‌نمایش و تأیید لمسی — بدون ارسال یا تماس خودکار.",
                fontSize = 12.sp,
                color = Nava.Primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                "• قرمز (${VoiceCommandsGuideOps.countFa(redCount)}): مسدود — هرگز اجرا نمی‌شود.",
                fontSize = 12.sp,
                color = Nava.Secondary,
                fontWeight = FontWeight.Bold
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("جستجو در فرمان‌ها و نمونه‌ها") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Nava.OnSurface,
                unfocusedTextColor = Nava.OnSurface,
                focusedBorderColor = Nava.Primary,
                unfocusedBorderColor = Nava.OutlineVariant,
                focusedLabelColor = Nava.Primary,
                unfocusedLabelColor = Nava.OnSurfaceVariant,
                cursorColor = Nava.Primary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        val filterOptions = listOf(
            null to "همه (${VoiceCommandsGuideOps.countFa(allEntries.size)})",
            VoiceRisk.GREEN to "سبز (${VoiceCommandsGuideOps.countFa(greenCount)})",
            VoiceRisk.YELLOW to "زرد (${VoiceCommandsGuideOps.countFa(yellowCount)})",
            VoiceRisk.RED to "قرمز (${VoiceCommandsGuideOps.countFa(redCount)})"
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filterOptions) { (risk, label) ->
                FilterChip(
                    selected = selectedRisk == risk,
                    onClick = { selectedRisk = risk },
                    label = { Text(label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Nava.PrimaryContainer,
                        selectedLabelColor = Nava.OnPrimaryContainer,
                        labelColor = Nava.OnSurface
                    )
                )
            }
        }

        if (visibleEntries.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().navaGlass(20).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "هیچ فرمانی با این جستجو پیدا نشد.",
                    fontSize = 14.sp,
                    color = Nava.OnSurfaceVariant
                )
            }
        } else {
            visibleEntries.forEach { entry ->
                VoiceGuideCard(entry = entry, onClick = { selectedEntry = entry })
            }
        }

        Column(
            Modifier.fillMaxWidth().navaGlass(20).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "شفافیت و حریم خصوصی",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Nava.Primary
            )
            Text(
                "محلی روی گوشی — این صفحه فقط راهنمای لمسی است و هیچ پیام، تماس، پرداخت، اتصال به مغازه یا ارسال به سرور انجام نمی‌دهد.",
                fontSize = 12.sp,
                color = Nava.OnSurfaceVariant
            )
        }

        Spacer(Modifier.height(8.dp))
    }

    selectedEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { selectedEntry = null },
            containerColor = Nava.SurfaceLow,
            titleContentColor = when (entry.risk) {
                VoiceRisk.GREEN -> Nava.PrimaryContainer
                VoiceRisk.YELLOW -> Nava.Primary
                VoiceRisk.RED -> Nava.Secondary
            },
            textContentColor = Nava.OnSurface,
            title = { Text(entry.titleFa, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        VoiceCommandsGuideOps.riskBadgeFa(entry.risk),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = when (entry.risk) {
                            VoiceRisk.GREEN -> Nava.PrimaryContainer
                            VoiceRisk.YELLOW -> Nava.Primary
                            VoiceRisk.RED -> Nava.Secondary
                        }
                    )
                    Text(
                        "نمونه فرمان: «${entry.samplePhraseFa}»",
                        fontSize = 13.sp,
                        color = Nava.OnSurface
                    )
                    Text(
                        "مرز فرمان: ${entry.boundaryFa}",
                        fontSize = 12.sp,
                        color = Nava.OnSurfaceVariant
                    )
                    if (entry.risk == VoiceRisk.YELLOW) {
                        Text(
                            "پیش‌نمایش: در اجرای واقعی این فرمان، پیش از هر اقدام متن یا جزئیات نمایش داده می‌شود و فقط با تأیید لمسی شما ادامه می‌یابد.",
                            fontSize = 12.sp,
                            color = Nava.Primary
                        )
                    } else if (entry.risk == VoiceRisk.RED) {
                        Text(
                            "مسدود: این فرمان در بایوس اجرا نمی‌شود.",
                            fontSize = 12.sp,
                            color = Nava.Secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedEntry = null }) {
                    Text("بستن", color = Nava.Primary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun VoiceGuideCard(entry: VoiceGuideEntry, onClick: () -> Unit) {
    val badgeColor = when (entry.risk) {
        VoiceRisk.GREEN -> Nava.PrimaryContainer
        VoiceRisk.YELLOW -> Nava.Primary
        VoiceRisk.RED -> Nava.Secondary
    }
    Column(
        Modifier
            .fillMaxWidth()
            .navaGlass(20)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                entry.titleFa,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Nava.OnSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                VoiceCommandsGuideOps.riskTitleFa(entry.risk),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = badgeColor
            )
        }
        Text(
            "نمونه: «${entry.samplePhraseFa}»",
            fontSize = 12.sp,
            color = badgeColor
        )
        Text(
            entry.boundaryFa,
            fontSize = 12.sp,
            color = Nava.OnSurfaceVariant
        )
        Text(
            entry.categoryFa,
            fontSize = 11.sp,
            color = Nava.OnSurfaceVariant.copy(alpha = 0.8f),
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Nava.SurfaceContainer.copy(alpha = 0.45f))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

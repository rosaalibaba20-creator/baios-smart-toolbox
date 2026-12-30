package ir.baios.toolbox.quicksearch

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.baiospage.BaiosCategory
import ir.baios.toolbox.catalog.CatalogDescriptor
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass

/**
 * بخش «جست‌وجوی سریع در خانه».
 * به کاربر اجازه می‌دهد نام قابلیت، ابزار یا بخش را جست‌وجو کرده و مستقیماً باز کند.
 */
@Composable
fun HomeQuickSearchSection(
    tools: List<CatalogDescriptor>,
    baiosCategories: List<BaiosCategory>,
    onOpenResult: (QuickSearchResult) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    val results = remember(query, tools, baiosCategories) {
        HomeQuickSearchEngine.search(query, tools, baiosCategories)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home-quick-search-section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "جست‌وجوی سریع در خانه",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Nava.OnSurface,
                modifier = Modifier.testTag("home-quick-search-title")
            )
            if (query.isNotBlank()) {
                Text(
                    "پاک کردن ✕",
                    fontSize = 12.sp,
                    color = Nava.PrimaryContainer,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable { query = "" }
                        .testTag("home-quick-search-clear")
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = {
                Text(
                    "نام قابلیت، ابزار یا بخش را بنویسید...",
                    fontSize = 13.sp,
                    color = Nava.OnSurfaceVariant
                )
            },
            leadingIcon = {
                Text("🔍", fontSize = 16.sp, modifier = Modifier.padding(start = 8.dp))
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    Box(
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Nava.SurfaceHigh)
                            .clickable { query = "" },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✕", fontSize = 11.sp, color = Nava.OnSurface)
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Nava.OnSurface,
                unfocusedTextColor = Nava.OnSurface,
                focusedBorderColor = Nava.PrimaryContainer,
                unfocusedBorderColor = Nava.GlassBorder,
                focusedContainerColor = Nava.SurfaceLowest.copy(alpha = 0.72f),
                unfocusedContainerColor = Nava.SurfaceLowest.copy(alpha = 0.55f),
                cursorColor = Nava.PrimaryContainer
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home-quick-search-input")
        )

        if (query.isNotBlank()) {
            if (results.isEmpty()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .navaGlass(18)
                        .padding(14.dp)
                        .testTag("home-quick-search-empty"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "نتیجه‌ای برای «$query» پیدا نشد.",
                        fontSize = 13.sp,
                        color = Nava.OnSurfaceVariant
                    )
                }
            } else {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .navaGlass(20)
                        .padding(10.dp)
                        .testTag("home-quick-search-results"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "${results.size} نتیجه برای «$query»:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.Primary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )

                    results.forEach { result ->
                        QuickSearchResultItem(
                            result = result,
                            onClick = { onOpenResult(result) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSearchResultItem(
    result: QuickSearchResult,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Nava.SurfaceContainer.copy(alpha = 0.50f))
            .semantics {
                contentDescription = "${result.title}، ${result.type.labelFa}"
                role = Role.Button
            }
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("quick-search-item-${result.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Nava.PrimaryContainer.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Text(result.emoji, fontSize = 18.sp)
        }

        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                result.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Nava.OnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                result.description,
                fontSize = 10.sp,
                color = Nava.OnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = when (result.type) {
                QuickSearchTargetType.TOOL -> Nava.PrimaryContainer.copy(alpha = 0.20f)
                QuickSearchTargetType.CAPABILITY -> Color(0xFF8B5CF6).copy(alpha = 0.20f)
                QuickSearchTargetType.SECTION -> Color(0xFF10B981).copy(alpha = 0.20f)
            }
        ) {
            Text(
                result.type.labelFa,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = when (result.type) {
                    QuickSearchTargetType.TOOL -> Nava.Primary
                    QuickSearchTargetType.CAPABILITY -> Color(0xFFC4B5FD)
                    QuickSearchTargetType.SECTION -> Color(0xFF6EE7B7)
                },
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }

        Text("←", fontSize = 12.sp, color = Nava.OnSurfaceVariant)
    }
}

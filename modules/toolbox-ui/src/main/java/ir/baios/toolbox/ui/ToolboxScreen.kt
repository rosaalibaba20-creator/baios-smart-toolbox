package ir.baios.toolbox.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as rowItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.baios.toolbox.catalogui.R
import ir.baios.toolbox.api.ToolEntry
import ir.baios.toolbox.api.RichToolEntry
import ir.baios.toolbox.media.MediaSuite
import ir.baios.toolbox.productivity.ProductivitySuite
import ir.baios.toolbox.catalog.CatalogDescriptor
import ir.baios.toolbox.catalog.CatalogItem
import ir.baios.toolbox.catalog.CatalogPage
import ir.baios.toolbox.catalog.FinalToolGroup
import ir.baios.toolbox.catalog.ToolWorkbench
import ir.baios.toolbox.catalog.buildGroupedCatalogItems
import ir.baios.toolbox.catalog.finalGroupOf
import ir.baios.toolbox.catalog.findTools
import ir.baios.toolbox.catalog.resolveDirectLink
import ir.baios.toolbox.catalog.sharedWorkbenches
import ir.baios.toolbox.catalog.workbenchForTool
import ir.baios.toolbox.converter.LengthTool
import ir.baios.toolbox.suite.EverydaySuite
import ir.baios.toolbox.suite.SuiteCategory

private data class ToolTile(
    val entry: ToolEntry,
    val descriptor: CatalogDescriptor,
    @DrawableRes val icon: Int,
    val accent: Color,
    val category: SuiteCategory,
    val finalGroup: FinalToolGroup = finalGroupOf(category)
)

private val lengthFinalGroup = finalGroupOf(SuiteCategory.CONVERT)
private val lengthWorkbench = workbenchForTool(LengthTool.id)

private val entries = listOf(
    ToolTile(
        LengthTool,
        CatalogDescriptor(
            LengthTool.id,
            LengthTool.title,
            LengthTool.description,
            listOf("اندازه", "واحد", "متر", "سانتی", lengthFinalGroup.label) +
                listOfNotNull(lengthWorkbench?.title)
        ),
        toolIcons.getValue(LengthTool.id),
        Mint,
        SuiteCategory.CONVERT,
        lengthFinalGroup
    )
) + (EverydaySuite.entries + MediaSuite.entries + ProductivitySuite.entries).map { tool ->
    val finalGroup = finalGroupOf(tool.category)
    val workbench = workbenchForTool(tool.id)
    val accent = when (finalGroup) {
        FinalToolGroup.TEXT_AND_LIST -> Color(0xFFB9ACFA)
        FinalToolGroup.MATH_AND_CONVERT -> Gold
        FinalToolGroup.LIFE_AND_FINANCE -> Mint
        FinalToolGroup.TIME_AND_PRODUCTIVITY -> Color(0xFF8FC5FA)
        FinalToolGroup.DATA_AND_DIGITAL -> Color(0xFFA8B8FF)
        FinalToolGroup.IMAGE_AND_DESIGN -> Color(0xFFF2A8C4)
        FinalToolGroup.PDF_DOCUMENTS -> Color(0xFFF0B784)
        FinalToolGroup.AUDIO_VIDEO -> Color(0xFF93D8E2)
        FinalToolGroup.DEVICE_TOOLS -> Color(0xFF9DD9DD)
    }
    ToolTile(
        tool,
        CatalogDescriptor(
            tool.id,
            tool.title,
            tool.description,
            tool.keywords + tool.category.label + finalGroup.label + listOfNotNull(workbench?.title)
        ),
        toolIcons.getValue(tool.id),
        accent,
        tool.category,
        finalGroup
    )
}

private val entriesById: Map<String, ToolTile> = entries.associateBy { it.entry.id }
private val knownToolIds: Set<String> = entriesById.keys

private fun persianNumber(number: Int): String =
    number.toString().map { if (it in '0'..'9') ('۰'.code + (it - '0')).toChar() else it }.joinToString("")

@Composable
fun ToolboxApp(initialToolId: String? = null, onClose: (() -> Unit)? = null) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("toolbox-ui", Context.MODE_PRIVATE) }
    var favorites by remember { mutableStateOf(prefs.getStringSet("favorites", emptySet())?.toSet().orEmpty()) }
    var recent by remember { mutableStateOf(prefs.getString("recent", "").orEmpty().split('|').filter { it.isNotBlank() }) }
    var selection by rememberSaveable(initialToolId) {
        mutableStateOf(resolveDirectLink(initialToolId, knownToolIds))
    }
    var listMode by rememberSaveable { mutableStateOf(prefs.getBoolean("aurora_list", false)) }
    var pageName by rememberSaveable { mutableStateOf(CatalogPage.ALL.name) }
    var query by rememberSaveable { mutableStateOf("") }
    val page = CatalogPage.valueOf(pageName)
    var groupName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedGroup = groupName?.let { name -> FinalToolGroup.entries.firstOrNull { it.name == name } }

    fun toggleFavorite(id: String) {
        favorites = if (id in favorites) favorites - id else favorites + id
        prefs.edit().putStringSet("favorites", favorites).apply()
    }

    fun openTool(id: String) {
        val resolved = resolveDirectLink(id, knownToolIds) ?: return
        selection = resolved
        recent = (listOf(resolved) + recent.filterNot { it == resolved }).take(30)
        prefs.edit().putString("recent", recent.joinToString("|")).apply()
    }

    BackHandler(enabled = selection != null || onClose != null) { if (selection != null) selection = null else onClose?.invoke() }
    Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent, contentColor = Pearl) {
        Box(modifier = Modifier.fillMaxSize()) {
            // One shared Aurora atmosphere behind all tools.
            ToolboxBackdrop()
            AnimatedContent(
                targetState = selection,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "toolbox-navigation"
            ) { target ->
                val active = target?.let { entriesById[it] }
                if (active == null) {
                    CatalogScreen(
                        page = page,
                        listMode = listMode,
                        onLayoutChange = { listMode = it; prefs.edit().putBoolean("aurora_list", it).apply() },
                        selectedGroup = selectedGroup,
                        onGroupChange = { groupName = it?.name },
                        query = query,
                        favorites = favorites,
                        recent = recent,
                        onPageChange = { newPage -> pageName = newPage.name; query = ""; groupName = null },
                        onClose = onClose,
                        onQueryChange = { query = it },
                        onOpen = ::openTool,
                        onFavorite = ::toggleFavorite
                    )
                } else {
                    ToolScreen(
                        tool = active,
                        favorite = active.entry.id in favorites,
                        workbench = workbenchForTool(active.entry.id),
                        onOpenSibling = ::openTool,
                        onBack = { selection = null },
                        onFavorite = { toggleFavorite(active.entry.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogScreen(
    listMode: Boolean,
    onLayoutChange: (Boolean) -> Unit,
    page: CatalogPage,
    selectedGroup: FinalToolGroup?,
    onGroupChange: (FinalToolGroup?) -> Unit,
    query: String,
    favorites: Set<String>,
    recent: List<String>,
    onPageChange: (CatalogPage) -> Unit,
    onQueryChange: (String) -> Unit,
    onOpen: (String) -> Unit,
    onFavorite: (String) -> Unit,
    onClose: (() -> Unit)?
) {
    val singleColumn = listMode || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f
    val visibleTools = findTools(entries.map { it.descriptor }, page, query, favorites, recent)
        .mapNotNull { item -> entriesById[item.id] }
        .filter { selectedGroup == null || it.finalGroup == selectedGroup }
    val useWorkbenches = page == CatalogPage.ALL && query.isBlank()
    val catalogItems = if (useWorkbenches) {
        buildGroupedCatalogItems(visibleTools.map { it.entry.id }, selectedGroup)
    } else {
        visibleTools.map { CatalogItem.SingleToolItem(it.entry.id) }
    }
    val title = when (page) {
        CatalogPage.ALL -> selectedGroup?.label ?: "همه ابزارها"
        CatalogPage.FAVORITES -> "علاقه‌مندی‌ها"
        CatalogPage.RECENT -> "اخیراً استفاده‌شده"
    }
    val countLabel = if (useWorkbenches && catalogItems.size != visibleTools.size) {
        "${persianNumber(visibleTools.size)} ابزار در ${persianNumber(catalogItems.size)} کارت"
    } else {
        "${persianNumber(visibleTools.size)} ابزار"
    }
    Scaffold(
        containerColor = Color.Transparent, contentColor = Pearl,
        bottomBar = { ToolboxNavigation(page, onPageChange) }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = if (singleColumn || catalogItems.size < 2) GridCells.Fixed(1) else GridCells.Adaptive(136.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding().testTag("catalog-grid"),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) { BrandHeader(onClose) }
            if (page == CatalogPage.ALL && query.isBlank() && selectedGroup == null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    ToolkitHero(entries.size, FinalToolGroup.entries.size, sharedWorkbenches.size)
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("جست‌وجوی ابزارها") },
                    singleLine = true,
                    leadingIcon = { Icon(painterResource(R.drawable.tb_ui_search), contentDescription = null, tint = Gold) },
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(painterResource(R.drawable.tb_ui_close), contentDescription = "پاک کردن جست‌وجو")
                            }
                        }
                    } else null,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        // Recessed neumorphic search well inside the glass.
                        focusedContainerColor = PanelLowest.copy(alpha = 0.72f),
                        unfocusedContainerColor = PanelLowest.copy(alpha = 0.72f),
                        focusedTextColor = Pearl,
                        unfocusedTextColor = Pearl,
                        focusedBorderColor = Lime,
                        unfocusedBorderColor = GlassBorder,
                        cursorColor = Lime,
                        unfocusedPlaceholderColor = Muted
                    )
                )
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterChip(selected = selectedGroup == null, onClick = { onGroupChange(null) }, label = { Text("همه") }) }
                    rowItems(FinalToolGroup.entries.toList(), key = { it.name }) { item ->
                        FilterChip(selected = selectedGroup == item, onClick = { onGroupChange(item) }, label = { Text(item.label) })
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(title, color = Pearl, style = MaterialTheme.typography.titleLarge)
                        Text(countLabel, color = Muted, style = MaterialTheme.typography.labelMedium)
                    }
                    androidx.compose.material3.TextButton(
                        onClick = { onLayoutChange(!listMode) },
                        modifier = Modifier.testTag("catalog-layout")
                    ) {
                        Text(if (listMode) "نمای کاشی‌ای" else "نمای فهرستی", color = AuroraPalette.Cyan)
                    }
                }
            }
            if (catalogItems.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(page, query)
                }
            } else {
                items(
                    items = catalogItems,
                    key = { it.key },
                    span = { item ->
                        if (item is CatalogItem.WorkbenchItem) GridItemSpan(maxLineSpan) else GridItemSpan(1)
                    }
                ) { item ->
                    when (item) {
                        is CatalogItem.WorkbenchItem -> {
                            val rep = entriesById[item.workbench.representativeToolId] ?: return@items
                            WorkbenchCard(
                                workbench = item.workbench,
                                representative = rep,
                                favoriteCount = item.workbench.toolIds.count { it in favorites },
                                onOpen = { onOpen(item.workbench.representativeToolId) }
                            )
                        }
                        is CatalogItem.SingleToolItem -> {
                            val tool = entriesById[item.toolId] ?: return@items
                            ToolCard(
                                tool = tool,
                                favorite = tool.entry.id in favorites,
                                onOpen = { onOpen(tool.entry.id) },
                                onFavorite = { onFavorite(tool.entry.id) },
                                wide = singleColumn || catalogItems.size == 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandHeader(onClose: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(listOf(PanelRaised.copy(alpha = 0.75f), Panel.copy(alpha = 0.65f))))
                .border(1.dp, GlassBorder, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(R.drawable.tb_ui_toolbox), contentDescription = null, tint = Gold, modifier = Modifier.size(32.dp))
        }
        Column(Modifier.weight(1f)) {
            Text("جعبه‌ابزار بایوس", color = Pearl, style = MaterialTheme.typography.headlineMedium)
            Text("ابزارهای زندگی هوشمند", color = Muted, style = MaterialTheme.typography.labelMedium)
        }
        if (onClose != null) IconButton(onClick = onClose) {
            Icon(painterResource(R.drawable.tb_ui_back_rtl), contentDescription = "بازگشت به برنامه میزبان", tint = Gold)
        }
    }
}

@Composable
private fun ToolkitHero(count: Int, groupCount: Int, workbenchCount: Int) {
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier = Modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(PanelRaised.copy(alpha = 0.72f), Panel.copy(alpha = 0.65f), PanelLowest.copy(alpha = 0.72f))))
            .border(1.dp, GlassBorder, shape).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("ابزارهای موجود", color = Gold, style = MaterialTheme.typography.labelLarge)
            Text(persianNumber(count), style = MaterialTheme.typography.headlineLarge, color = Pearl)
            Text(
                "${persianNumber(groupCount)} گروه نهایی • ${persianNumber(workbenchCount)} میز کار مشترک",
                color = Muted,
                style = MaterialTheme.typography.labelMedium
            )
        }
        Box(modifier = Modifier.size(74.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                drawCircle(Gold.copy(alpha = .13f), radius = r)
                drawCircle(Gold.copy(alpha = .29f), radius = r * .86f, style = Stroke(1.dp.toPx()))
                drawCircle(Mint.copy(alpha = .23f), radius = r * .60f, style = Stroke(1.dp.toPx()))
                drawCircle(Gold, radius = 3.dp.toPx(), center = Offset(center.x + r * .75f, center.y - r * .42f))
                drawCircle(Mint, radius = 2.5.dp.toPx(), center = Offset(center.x - r * .58f, center.y + r * .63f))
            }
            Icon(painterResource(R.drawable.tb_ui_toolbox), contentDescription = null, tint = Gold, modifier = Modifier.size(40.dp))
        }
    }
}

@Composable
private fun WorkbenchCard(
    workbench: ToolWorkbench,
    representative: ToolTile,
    favoriteCount: Int,
    onOpen: () -> Unit
) {
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = AuroraPalette.ReadingPanel, contentColor = Pearl),
        border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorder)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ToolSymbol(representative, 56)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(workbench.title, style = MaterialTheme.typography.titleMedium, color = Gold)
                    if (favoriteCount > 0) {
                        Text(
                            "★ ${persianNumber(favoriteCount)}",
                            color = Gold,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                Text(
                    workbench.description,
                    color = Muted,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    "${persianNumber(workbench.toolIds.size)} ابزار در یک میز کار مشترک",
                    color = Mint,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun ToolSymbol(tool: ToolTile, size: Int = 58) {
    val shape = RoundedCornerShape(19.dp)
    Box(
        modifier = Modifier.size(size.dp).clip(shape)
            .background(Brush.linearGradient(listOf(tool.accent.copy(alpha = .40f), AuroraPalette.Violet.copy(alpha = .22f), PanelLowest)))
            .border(1.dp, tool.accent.copy(alpha = .68f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(tool.icon), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size((size * .66f).dp))
    }
}

@Composable
private fun FavoriteButton(favorite: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painterResource(if (favorite) R.drawable.tb_ui_star_filled else R.drawable.tb_ui_star),
            contentDescription = if (favorite) "حذف از علاقه‌مندی‌ها" else "افزودن به علاقه‌مندی‌ها",
            tint = if (favorite) Gold else Muted
        )
    }
}

@Composable
private fun ToolCard(tool: ToolTile, favorite: Boolean, onOpen: () -> Unit, onFavorite: () -> Unit, wide: Boolean) {
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = AuroraPalette.ReadingPanel, contentColor = Pearl),
        border = androidx.compose.foundation.BorderStroke(1.dp, Brush.linearGradient(listOf(
            tool.accent.copy(alpha = .72f), GlassBorder, AuroraPalette.Violet.copy(alpha = .65f)
        )))
    ) {
        if (wide) {
            Row(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ToolSymbol(tool)
                Column(Modifier.weight(1f)) {
                    Text(tool.entry.title, color = Pearl, style = MaterialTheme.typography.titleLarge)
                    Text(tool.entry.description, color = Muted, style = MaterialTheme.typography.bodyMedium)
                }
                FavoriteButton(favorite, onFavorite)
            }
        } else {
            Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(tool.accent.copy(alpha = .14f), Color.Transparent))).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ToolSymbol(tool, 48)
                    Spacer(Modifier.weight(1f))
                    FavoriteButton(favorite, onFavorite)
                }
                Text(tool.entry.title, color = Pearl, style = MaterialTheme.typography.titleMedium)
                Text(tool.entry.description, color = Muted, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun EmptyState(page: CatalogPage, query: String) {
    val message = when {
        query.isNotBlank() -> "ابزاری با این عبارت پیدا نشد."
        page == CatalogPage.FAVORITES -> "با لمس ستاره کنار هر ابزار، آن را اینجا نگه دارید."
        page == CatalogPage.RECENT -> "ابزارهایی که باز می‌کنید، اینجا نمایش داده می‌شوند."
        else -> "هنوز ابزاری ثبت نشده است."
    }
    Surface(shape = RoundedCornerShape(24.dp), color = Panel.copy(alpha = 0.65f), border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorder), modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(painterResource(if (page == CatalogPage.FAVORITES) R.drawable.tb_ui_star else R.drawable.tb_ui_search),
                contentDescription = null, tint = Gold, modifier = Modifier.size(34.dp))
            Text(message, textAlign = TextAlign.Center, color = Muted)
        }
    }
}

@Composable
private fun ToolboxNavigation(page: CatalogPage, onPageChange: (CatalogPage) -> Unit) {
    val colors = NavigationBarItemDefaults.colors(
        // Phosphor lime marks only the active tab, with dark olive text.
        selectedIconColor = OnLime,
        selectedTextColor = Gold,
        indicatorColor = Lime,
        unselectedIconColor = Muted,
        unselectedTextColor = Muted
    )
    NavigationBar(containerColor = AuroraPalette.ReadingPanel, windowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)) {
        listOf(
            Triple(CatalogPage.ALL, "ابزارها", R.drawable.tb_ui_toolbox),
            Triple(CatalogPage.FAVORITES, "علاقه‌مندی‌ها", R.drawable.tb_ui_star),
            Triple(CatalogPage.RECENT, "اخیر", R.drawable.tb_ui_history)
        ).forEach { (item, label, icon) ->
            NavigationBarItem(
                selected = page == item,
                onClick = { onPageChange(item) },
                icon = { Icon(painterResource(icon), contentDescription = null) },
                label = { Text(label) },
                colors = colors
            )
        }
    }
}

@Composable
private fun ToolScreen(
    tool: ToolTile,
    favorite: Boolean,
    workbench: ToolWorkbench?,
    onOpenSibling: (String) -> Unit,
    onBack: () -> Unit,
    onFavorite: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.tb_ui_back_rtl), contentDescription = "بازگشت به جعبه‌ابزار")
            }
            Spacer(Modifier.weight(1f))
            FavoriteButton(favorite, onFavorite)
        }
        if (workbench != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Panel.copy(alpha = 0.65f),
                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(workbench.title, modifier = Modifier.weight(1f), color = Gold, style = MaterialTheme.typography.labelLarge)
                        Text("${persianNumber(workbench.toolIds.size)} ابزار", color = Muted, style = MaterialTheme.typography.labelSmall)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems(workbench.toolIds, key = { it }) { siblingId ->
                            val sibling = entriesById[siblingId] ?: return@rowItems
                            FilterChip(
                                selected = siblingId == tool.entry.id,
                                onClick = { if (siblingId != tool.entry.id) onOpenSibling(siblingId) },
                                label = { Text(sibling.entry.title) }
                            )
                        }
                    }
                }
            }
        }
        ToolSymbol(tool, 72)
        Text(tool.entry.title, color = Pearl, style = MaterialTheme.typography.headlineLarge)
        Text(tool.entry.description, color = Muted, style = MaterialTheme.typography.bodyLarge)
        Surface(shape = RoundedCornerShape(18.dp), color = Panel.copy(alpha = 0.65f), border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorder), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("راهنمای استفاده", color = Gold, style = MaterialTheme.typography.labelLarge)
                Text((tool.entry as? RichToolEntry)?.instructionsFa
                    ?: "مقدار متر را وارد کنید؛ معادل سانتی‌متر نمایش داده می‌شود.",
                    color = Pearl, style = MaterialTheme.typography.bodyMedium)
            }
        }
        tool.entry.Content()
        Spacer(Modifier.height(12.dp))
    }
}

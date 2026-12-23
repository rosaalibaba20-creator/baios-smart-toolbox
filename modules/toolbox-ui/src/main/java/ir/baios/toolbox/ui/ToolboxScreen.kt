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
import ir.baios.toolbox.catalog.CatalogPage
import ir.baios.toolbox.catalog.findTools
import ir.baios.toolbox.converter.LengthTool
import ir.baios.toolbox.suite.EverydaySuite
import ir.baios.toolbox.suite.SuiteCategory

private data class ToolTile(
    val entry: ToolEntry,
    val descriptor: CatalogDescriptor,
    @DrawableRes val icon: Int,
    val accent: Color,
    val category: SuiteCategory
)

private val entries = listOf(
    ToolTile(
        LengthTool,
        CatalogDescriptor(LengthTool.id, LengthTool.title, LengthTool.description, listOf("اندازه", "واحد", "متر", "سانتی")),
        toolIcons.getValue(LengthTool.id),
        Mint,
        SuiteCategory.CONVERT
    )
) + (EverydaySuite.entries + MediaSuite.entries + ProductivitySuite.entries).map { tool ->
    val accent = when (tool.category) {
        SuiteCategory.TEXT -> Color(0xFFB9ACFA)
        SuiteCategory.LIST -> Color(0xFFF0B784)
        SuiteCategory.MATH -> Gold
        SuiteCategory.LIFE -> Mint
        SuiteCategory.TIME -> Color(0xFF8FC5FA)
        SuiteCategory.DIGITAL -> Color(0xFF9DD9DD)
        SuiteCategory.DESIGN -> Color(0xFFF2A8C4)
        SuiteCategory.DATA -> Color(0xFFA8B8FF)
        SuiteCategory.CONVERT -> Mint
        SuiteCategory.IMAGE -> Color(0xFFF2A8C4)
        SuiteCategory.PDF -> Color(0xFFF0B784)
        SuiteCategory.PRODUCTIVITY -> Color(0xFFB9ACFA)
        SuiteCategory.DEVICE -> Color(0xFF8FC5FA)
        SuiteCategory.AUDIO -> Color(0xFF93D8E2)
    }
    ToolTile(tool, CatalogDescriptor(tool.id, tool.title, tool.description, tool.keywords + tool.category.label),
        toolIcons.getValue(tool.id), accent, tool.category)
}

private fun persianNumber(number: Int): String =
    number.toString().map { if (it in '0'..'9') ('۰'.code + (it - '0')).toChar() else it }.joinToString("")

@Composable
fun ToolboxApp(initialToolId: String? = null, onClose: (() -> Unit)? = null) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("toolbox-ui", Context.MODE_PRIVATE) }
    var favorites by remember { mutableStateOf(prefs.getStringSet("favorites", emptySet())?.toSet().orEmpty()) }
    var recent by remember { mutableStateOf(prefs.getString("recent", "").orEmpty().split('|').filter { it.isNotBlank() }) }
    var selection by rememberSaveable(initialToolId) { mutableStateOf(initialToolId?.takeIf { id -> entries.any { it.entry.id == id } }) }
    var pageName by rememberSaveable { mutableStateOf(CatalogPage.ALL.name) }
    var query by rememberSaveable { mutableStateOf("") }
    val page = CatalogPage.valueOf(pageName)
    var categoryName by rememberSaveable { mutableStateOf<String?>(null) }
    val category = categoryName?.let { name -> SuiteCategory.entries.firstOrNull { it.name == name } }

    fun toggleFavorite(id: String) {
        favorites = if (id in favorites) favorites - id else favorites + id
        prefs.edit().putStringSet("favorites", favorites).apply()
    }

    fun openTool(id: String) {
        selection = id
        recent = (listOf(id) + recent.filterNot { it == id }).take(30)
        prefs.edit().putString("recent", recent.joinToString("|")).apply()
    }

    BackHandler(enabled = selection != null || onClose != null) { if (selection != null) selection = null else onClose?.invoke() }
    Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF211634), Ink, Color(0xFF110D1D)))
            )
        ) {
            AnimatedContent(
                targetState = selection,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "toolbox-navigation"
            ) { target ->
                val active = entries.firstOrNull { it.entry.id == target }
                if (active == null) {
                    CatalogScreen(
                        page = page,
                        category = category,
                        onCategoryChange = { categoryName = it?.name },
                        query = query,
                        favorites = favorites,
                        recent = recent,
                        onPageChange = { newPage -> pageName = newPage.name; query = ""; categoryName = null },
                        onClose = onClose,
                        onQueryChange = { query = it },
                        onOpen = ::openTool,
                        onFavorite = ::toggleFavorite
                    )
                } else {
                    ToolScreen(active, active.entry.id in favorites, { selection = null }) {
                        toggleFavorite(active.entry.id)
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogScreen(
    page: CatalogPage,
    category: SuiteCategory?,
    onCategoryChange: (SuiteCategory?) -> Unit,
    query: String,
    favorites: Set<String>,
    recent: List<String>,
    onPageChange: (CatalogPage) -> Unit,
    onQueryChange: (String) -> Unit,
    onOpen: (String) -> Unit,
    onFavorite: (String) -> Unit,
    onClose: (() -> Unit)?
) {
    val visible = findTools(entries.map { it.descriptor }, page, query, favorites, recent)
        .mapNotNull { item -> entries.firstOrNull { it.entry.id == item.id } }
        .filter { category == null || it.category == category }
    val title = when (page) {
        CatalogPage.ALL -> category?.label ?: "همه ابزارها"
        CatalogPage.FAVORITES -> "علاقه‌مندی‌ها"
        CatalogPage.RECENT -> "اخیراً استفاده‌شده"
    }
    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = { ToolboxNavigation(page, onPageChange) }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = if (visible.size < 2) GridCells.Fixed(1) else GridCells.Adaptive(150.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) { BrandHeader(onClose) }
            if (page == CatalogPage.ALL && query.isBlank() && category == null) {
                item(span = { GridItemSpan(maxLineSpan) }) { ToolkitHero(entries.size) }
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
                        focusedContainerColor = Panel,
                        unfocusedContainerColor = Panel,
                        focusedBorderColor = Gold,
                        unfocusedBorderColor = PanelRaised,
                        unfocusedPlaceholderColor = Muted
                    )
                )
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterChip(selected=category==null,onClick={onCategoryChange(null)},label={Text("همه")}) }
                    rowItems(SuiteCategory.entries.toList(),key={it.name}) { item ->
                        FilterChip(selected=category==item,onClick={onCategoryChange(item)},label={Text(item.label)})
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    Text(persianNumber(visible.size) + " ابزار", color = Muted, style = MaterialTheme.typography.labelMedium)
                }
            }
            if (visible.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(page, query)
                }
            } else {
                items(visible, key = { it.entry.id }) { tool ->
                    ToolCard(
                        tool = tool,
                        favorite = tool.entry.id in favorites,
                        onOpen = { onOpen(tool.entry.id) },
                        onFavorite = { onFavorite(tool.entry.id) },
                        wide = visible.size == 1
                    )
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
                .background(Brush.linearGradient(listOf(Color(0xFF543974), Panel)))
                .border(1.dp, Gold.copy(alpha = .35f), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(R.drawable.tb_ui_toolbox), contentDescription = null, tint = Gold, modifier = Modifier.size(32.dp))
        }
        Column(Modifier.weight(1f)) {
            Text("جعبه‌ابزار بایوس", style = MaterialTheme.typography.headlineMedium)
            Text("ابزارهای زندگی هوشمند", color = Muted, style = MaterialTheme.typography.labelMedium)
        }
        if (onClose != null) IconButton(onClick = onClose) {
            Icon(painterResource(R.drawable.tb_ui_back_rtl), contentDescription = "بازگشت به برنامه میزبان", tint = Gold)
        }
    }
}

@Composable
private fun ToolkitHero(count: Int) {
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier = Modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF4C3266), Color(0xFF322242), Color(0xFF202C3D))))
            .border(1.dp, Gold.copy(alpha = .30f), shape).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("ابزارهای موجود", color = Gold, style = MaterialTheme.typography.labelLarge)
            Text(persianNumber(count), style = MaterialTheme.typography.headlineLarge, color = Pearl)
        }
        Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                drawCircle(Gold.copy(alpha = .13f), radius = r)
                drawCircle(Gold.copy(alpha = .29f), radius = r * .86f, style = Stroke(1.dp.toPx()))
                drawCircle(Mint.copy(alpha = .23f), radius = r * .60f, style = Stroke(1.dp.toPx()))
                drawCircle(Gold, radius = 3.dp.toPx(), center = Offset(center.x + r * .75f, center.y - r * .42f))
                drawCircle(Mint, radius = 2.5.dp.toPx(), center = Offset(center.x - r * .58f, center.y + r * .63f))
            }
            Icon(painterResource(R.drawable.tb_ui_toolbox), contentDescription = null, tint = Gold, modifier = Modifier.size(54.dp))
        }
    }
}

@Composable
private fun ToolSymbol(tool: ToolTile, size: Int = 58) {
    val shape = RoundedCornerShape(19.dp)
    Box(
        modifier = Modifier.size(size.dp).clip(shape)
            .background(Brush.linearGradient(listOf(tool.accent.copy(alpha = .24f), tool.accent.copy(alpha = .07f))))
            .border(1.dp, tool.accent.copy(alpha = .30f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(tool.icon), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size((size * .51f).dp))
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
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Panel),
        border = androidx.compose.foundation.BorderStroke(1.dp, PanelRaised)
    ) {
        if (wide) {
            Row(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ToolSymbol(tool)
                Column(Modifier.weight(1f)) {
                    Text(tool.entry.title, style = MaterialTheme.typography.titleLarge)
                    Text(tool.entry.description, color = Muted, style = MaterialTheme.typography.bodyMedium)
                }
                FavoriteButton(favorite, onFavorite)
            }
        } else {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ToolSymbol(tool, 46)
                    Spacer(Modifier.weight(1f))
                    FavoriteButton(favorite, onFavorite)
                }
                Text(tool.entry.title, style = MaterialTheme.typography.titleMedium)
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
    Surface(shape = RoundedCornerShape(24.dp), color = Panel, modifier = Modifier.fillMaxWidth()) {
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
        selectedIconColor = Gold,
        selectedTextColor = Gold,
        indicatorColor = Color(0xFF473653),
        unselectedIconColor = Muted,
        unselectedTextColor = Muted
    )
    NavigationBar(containerColor = Color(0xFF231B33)) {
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
private fun ToolScreen(tool: ToolTile, favorite: Boolean, onBack: () -> Unit, onFavorite: () -> Unit) {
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
        ToolSymbol(tool, 72)
        Text(tool.entry.title, style = MaterialTheme.typography.headlineLarge)
        Text(tool.entry.description, color = Muted, style = MaterialTheme.typography.bodyLarge)
        Surface(shape = RoundedCornerShape(18.dp), color = Panel, modifier = Modifier.fillMaxWidth()) {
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

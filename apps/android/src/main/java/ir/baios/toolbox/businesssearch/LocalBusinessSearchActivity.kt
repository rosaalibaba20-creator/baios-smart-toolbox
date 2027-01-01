package ir.baios.toolbox.businesssearch

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import ir.baios.toolbox.R
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.ui.AuroraArt
import ir.baios.toolbox.ui.AuroraIllustration
import ir.baios.toolbox.ui.AuroraPalette
import ir.baios.toolbox.voice.SpeechCapture
import java.util.Calendar
import java.util.Locale

/**
 * «محله هوشمند من» — محدوده فقط شهر همدان.
 * - نمای اصلی: کسب‌وکار واقعی منبع‌دار، OpenStreetMap و ثبت تأییدشده ادمین.
 * - داده ساختگی فقط در آزمایشگاه جدا و روشن، پیش‌فرض خاموش.
 * - No real GPS permission, no location persistence, no server upload,
 *   no real SMS/call/order/payment/shop connection.
 * - Searches, favorites, and reminders stay strictly on-device.
 */
class LocalBusinessSearchActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    LocalBusinessSearchScreen(onBack = { finish() })
                }
            }
        }
    }
}

@Composable
private fun LocalBusinessSearchScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var selectedBusiness by remember { mutableStateOf<LocalBusiness?>(null) }
    var favoriteIds by remember { mutableStateOf(LocalBusinessSearchStore.favoriteIds(context)) }
    var reminderIds by remember { mutableStateOf(LocalBusinessSearchStore.reminderIds(context)) }
    var recentSearches by remember { mutableStateOf(LocalBusinessSearchStore.recentSearches(context)) }

    var query by remember { mutableStateOf("") }
    var selectedNeighborhood by remember { mutableStateOf(HamedanDemoData.neighborhoods.first()) }
    var customMapPoint by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var usingTemporaryCurrentLocation by remember { mutableStateOf(false) }
    var showDemoMap by remember { mutableStateOf(false) }
    var showLocationConsent by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(BusinessSearchFilter()) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var adminEntries by remember { mutableStateOf(AdminBusinessStore.load(context)) }
    var osmApprovedIds by remember { mutableStateOf(OsmReviewStore.approvedIds(context)) }
    var osmHiddenIds by remember { mutableStateOf(OsmReviewStore.hiddenIds(context)) }
    var showAdmin by remember { mutableStateOf(false) }
    var showAllCategories by remember { mutableStateOf(false) }
    var showAreaPicker by remember { mutableStateOf(false) }
    var showFavoritesOnly by remember { mutableStateOf(false) }
    var selectedTile by remember { mutableStateOf<String?>(null) }
    var visibleCount by remember { mutableStateOf(4) }
    var showLab by remember { mutableStateOf(false) }
    LaunchedEffect(query, filter, showLab, showFavoritesOnly) { visibleCount = 4 }
    var navigationBusiness by remember { mutableStateOf<LocalBusiness?>(null) }
    val osmBusinesses = OsmHamedanBusinesses.seeds
        .filter { it.id !in osmHiddenIds }
        .mapNotNull { OsmHamedanBusinesses.toLocalBusiness(it, it.id in osmApprovedIds) }
    val mainBusinesses = NeighborhoodDataOps.mainBusinesses(adminEntries, osmBusinesses)
    // آزمایشگاه و نمای اصلی هرگز در یک فهرست مخلوط نمی‌شوند.
    val labBusinesses = NeighborhoodDataOps.labBusinesses(adminEntries)
    val allBusinesses = if (showLab) labBusinesses else mainBusinesses

    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val refX = customMapPoint?.first ?: selectedNeighborhood.x
    val refY = customMapPoint?.second ?: selectedNeighborhood.y

    val searchSpeechCapture = remember {
        SpeechCapture(
            context = context,
            onResult = { spoken ->
                query = spoken
                recentSearches = LocalBusinessSearchStore.addRecentSearch(context, spoken)
                feedback = "جست‌وجوی صوتی ثبت شد: «$spoken»"
            },
            onStatus = { feedback = it },
            onError = { feedback = it },
        )
    }
    DisposableEffect(Unit) { onDispose { searchSpeechCapture.destroy() } }
    val searchMicPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) searchSpeechCapture.start("نام یا نوع کسب‌وکار را بگویید")
        else feedback = "برای جست‌وجوی صوتی، اجازه میکروفون لازم است؛ متن را بنویسید."
    }
    fun launchSearchVoice() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            searchSpeechCapture.start("نام یا نوع کسب‌وکار را بگویید")
        } else {
            searchMicPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    navigationBusiness?.let { biz ->
        NavigationChoiceDialog(
            business = biz,
            onDismiss = { navigationBusiness = null },
            onChoose = { app ->
                val opened = BusinessNavigationOps.open(context, app, biz)
                navigationBusiness = null
                feedback = if (opened) {
                    if (biz.latitude != null) {
                        "مسیریابی با ${app.titleFa} باز شد؛ مسیر از موقعیت فعلی شما تا نشانی ثبت‌شده در OpenStreetMap."
                    } else {
                        "مسیریابی با ${app.titleFa} باز شد؛ مسیر از موقعیت فعلی شما تا مرکز تقریبی ${biz.neighborhoodNameFa} در شهر همدان."
                    }
                } else {
                    "برنامه ${app.titleFa} و نسخه وب آن روی این گوشی باز نشد."
                }
            }
        )
    }

    selectedBusiness?.let { biz ->
        BusinessDetailView(
            business = biz,
            distanceKm = if (biz.isDemo) {
                LocalBusinessSearchOps.distanceKm(refX, refY, biz.x, biz.y)
            } else {
                null
            },
            isOpenNow = LocalBusinessSearchOps.isOpenAt(biz, currentHour),
            isFavorite = biz.id in favoriteIds,
            isReminder = biz.id in reminderIds,
            onBack = { selectedBusiness = null },
            onToggleFavorite = {
                favoriteIds = LocalBusinessSearchStore.toggleFavorite(context, biz.id)
            },
            onToggleReminder = {
                reminderIds = LocalBusinessSearchStore.toggleReminder(context, biz.id)
            },
            onNavigate = { navigationBusiness = biz }
        )
        return
    }

    val results = remember(refX, refY, query, filter, currentHour, adminEntries, osmApprovedIds, osmHiddenIds, showLab) {
        LocalBusinessSearchOps.searchAndRank(
            businesses = allBusinesses,
            refX = refX,
            refY = refY,
            rawQuery = query,
            filter = filter,
            currentHour = currentHour
        )
    }
    // کاتالوگ مشترک محله هوشمند در همان صفحه اصلی: جست‌وجوی کالا با بودجه
    // معتبر، پیشنهاد فعال با انقضای ثابت و خرید آزمایشی متصل به دفتر QR.
    val catalogHits = remember(query) {
        NeighborhoodSmartOps.searchCatalog(query, System.currentTimeMillis()).take(10)
    }
    var catalogFeedback by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // هدر کوچک: خانه، عنوان شهر و شهر ثابت همدان.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(16.dp))
                    .background(AuroraPalette.Panel)
                    .border(1.dp, Color(0xFFBCA2ED).copy(alpha = 0.36f), RoundedCornerShape(16.dp))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Image(painterResource(R.drawable.entry_home),
                    contentDescription = "بازگشت به خانه", modifier = Modifier.size(23.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    if (showLab) "آزمایشگاه نمایشی" else "شهر هوشمند من",
                    fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = AuroraPalette.Text
                )
                Text("بایوس • فقط شهر همدان", fontSize = 11.sp, color = Color(0xFF70E2CC))
            }
            Text(
                "⌖ همدان", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AuroraPalette.Gold,
                modifier = Modifier.clip(RoundedCornerShape(14.dp))
                    .background(AuroraPalette.Panel)
                    .border(1.dp, Color(0xFFBCA2ED).copy(alpha = 0.36f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }

        AuroraCityHero(labMode = showLab)

        // جست‌وجوی فارسی با میکروفن طلایی؛ همان منطق موجود.
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp)
                .clip(RoundedCornerShape(21.dp))
                .background(AuroraPalette.Panel.copy(alpha = 0.92f))
                .border(1.dp, Color(0xFFBCA2ED).copy(alpha = 0.36f), RoundedCornerShape(21.dp))
                .padding(7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("مثلاً فرش ملی، پزشک، رستوران…", fontSize = 13.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = AuroraPalette.Text,
                    unfocusedTextColor = AuroraPalette.Text,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedPlaceholderColor = AuroraPalette.Muted,
                    unfocusedPlaceholderColor = AuroraPalette.Muted,
                    cursorColor = AuroraPalette.Gold
                ),
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(15.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFFFE6A3), AuroraPalette.Gold)))
                    .clickable { launchSearchVoice() },
                contentAlignment = Alignment.Center
            ) {
                AuroraIllustration(AuroraArt.MIC, Modifier.size(30.dp), "جست‌وجوی صوتی")
            }
        }
        if (recentSearches.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(recentSearches) { item ->
                    FilterChip(
                        selected = false,
                        onClick = { query = item },
                        label = { Text(item, fontSize = 11.sp) }
                    )
                }
            }
        }

        // محدوده دستی؛ پیش‌فرض همه شهر همدان، بدون موقعیت گوشی.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("محدوده", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AuroraPalette.Text)
            Box(
                Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp))
                    .background(AuroraPalette.Panel)
                    .border(1.dp, Color(0xFFBCA2ED).copy(alpha = 0.36f), RoundedCornerShape(14.dp))
                    .clickable { showAreaPicker = !showAreaPicker }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    (if (customMapPoint != null || usingTemporaryCurrentLocation) {
                        "نقطه انتخابی در همدان"
                    } else if (selectedNeighborhood.id == HamedanDemoData.neighborhoods.first().id) {
                        "همه شهر همدان"
                    } else {
                        selectedNeighborhood.nameFa
                    }) + "  ⌄",
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AuroraPalette.Text
                )
            }
            Text(
                "بدون استفاده از موقعیت گوشی", fontSize = 11.sp, color = AuroraPalette.Muted,
                modifier = Modifier.weight(1f)
            )
        }
        if (showAreaPicker) {
            Column(
                Modifier.fillMaxWidth().navaGlass(18).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(HamedanDemoData.neighborhoods, key = { it.id }) { n ->
                        FilterChip(
                            selected = customMapPoint == null && !usingTemporaryCurrentLocation && selectedNeighborhood.id == n.id,
                            onClick = {
                                selectedNeighborhood = n
                                customMapPoint = null
                                usingTemporaryCurrentLocation = false
                                feedback = "محله انتخاب شد: ${n.nameFa}"
                            },
                            label = { Text(n.nameFa, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Nava.PrimaryContainer,
                                selectedLabelColor = Nava.OnPrimaryContainer,
                                labelColor = Nava.OnSurface
                            )
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showDemoMap = !showDemoMap }, modifier = Modifier.weight(1f)) {
                        Text(if (showDemoMap) "بستن نقشه نمایشی" else "انتخاب روی نقشه نمایشی",
                            fontSize = 12.sp, color = Nava.Primary)
                    }
                    OutlinedButton(onClick = { showLocationConsent = true }, modifier = Modifier.weight(1f)) {
                        Text("موقعیت فعلی من", fontSize = 12.sp, color = Nava.PrimaryContainer)
                    }
                }
                if (showDemoMap) {
                    HamedanDemoMap(
                        refX = refX, refY = refY,
                        onPickPoint = { x, y ->
                            customMapPoint = x to y
                            usingTemporaryCurrentLocation = false
                            feedback = "موقعیت روی نقشه نمایشی انتخاب شد (ذخیره یا ارسال نمی‌شود)."
                        }
                    )
                }
            }
        }

        // چهار کاشی اولویت‌دار + «همه اصناف» در همان صفحه.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("دنبال چی هستی؟", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold,
                color = AuroraPalette.Text, modifier = Modifier.weight(1f))
            Text("انتخاب سریع", fontSize = 11.sp, color = AuroraPalette.Muted)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CityCategoryTile("فرش و خانه", R.drawable.city_carpet, selectedTile == "carpet",
                Modifier.weight(1f)) {
                selectedTile = "carpet"; showLab = false; query = "فرش"; filter = BusinessSearchFilter()
            }
            CityCategoryTile("سلامت", R.drawable.city_medical, selectedTile == "health",
                Modifier.weight(1f)) {
                selectedTile = "health"; showLab = false; query = ""
                filter = BusinessSearchFilter(selectedCategory = BusinessCategory.HEALTH)
            }
            CityCategoryTile("پوشاک", R.drawable.city_clothes, selectedTile == "clothing",
                Modifier.weight(1f)) {
                selectedTile = "clothing"; showLab = false; query = ""
                filter = BusinessSearchFilter(selectedCategory = BusinessCategory.CLOTHING)
            }
            CityCategoryTile("غذا و کافه", R.drawable.city_food, selectedTile == "food",
                Modifier.weight(1f)) {
                selectedTile = "food"; showLab = false; query = ""
                filter = BusinessSearchFilter(selectedCategory = BusinessCategory.FOOD)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (showAllCategories) AuroraPalette.Raised else AuroraPalette.Panel)
                    .border(1.dp, if (showAllCategories) AuroraPalette.Gold
                        else Color(0xFFBCA2ED).copy(alpha = 0.36f), RoundedCornerShape(14.dp))
                    .clickable { showAllCategories = !showAllCategories }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text("همه اصناف  ⌄", fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    color = AuroraPalette.Text)
            }
            TextButton(onClick = { showAdmin = !showAdmin }) {
                Text(if (showAdmin) "بستن پنل ادمین" else "پنل ادمین", fontSize = 12.sp, color = AuroraPalette.Gold)
            }
            TextButton(onClick = { showLab = !showLab }) {
                Text(if (showLab) "نمای اصلی" else "آزمایشگاه جدا", fontSize = 12.sp, color = AuroraPalette.Lime)
            }
        }
        if (showAllCategories) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CityCategoryTile("آرایشی و بهداشتی", R.drawable.city_beauty, selectedTile == "beauty",
                    Modifier.weight(1f)) {
                    selectedTile = "beauty"; showLab = false; query = ""
                    filter = BusinessSearchFilter(selectedCategory = BusinessCategory.BEAUTY)
                }
                CityCategoryTile("تعمیرات", R.drawable.city_repair, selectedTile == "repairs",
                    Modifier.weight(1f)) {
                    selectedTile = "repairs"; showLab = false; query = ""
                    filter = BusinessSearchFilter(selectedCategory = BusinessCategory.REPAIRS)
                }
                CityCategoryTile("خدمات خانه", R.drawable.city_home_services, selectedTile == "home",
                    Modifier.weight(1f)) {
                    selectedTile = "home"; showLab = false; query = ""
                    filter = BusinessSearchFilter(selectedCategory = BusinessCategory.HOME_SERVICES)
                }
                CityCategoryTile("آموزش", R.drawable.city_education, selectedTile == "education",
                    Modifier.weight(1f)) {
                    selectedTile = "education"; showLab = false; query = ""
                    filter = BusinessSearchFilter(selectedCategory = BusinessCategory.EDUCATION)
                }
                CityCategoryTile("سایر", R.drawable.city_storefront, selectedTile == "other",
                    Modifier.weight(1f)) {
                    selectedTile = "other"; showLab = false; query = ""
                    filter = BusinessSearchFilter(selectedCategory = BusinessCategory.OTHER)
                }
            }
        }
        if (showLab) {
            Text(
                "حالت آزمایشگاه: فقط داده ساختگی نمایشی دیده می‌شود و هیچ کسب‌وکار واقعی در این فهرست نیست.",
                fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AuroraPalette.Lime
            )
        }
        if (showAdmin) {
            AdminRegistrationPanel(
                entries = adminEntries,
                onAdd = { entry ->
                    adminEntries = AdminBusinessStore.add(context, entry)
                    feedback = if (entry.approved) {
                        "کسب‌وکار ثبت و تأیید شد و در جست‌وجوی همین گوشی دیده می‌شود."
                    } else {
                        "کسب‌وکار ثبت شد؛ تا تأیید ادمین در جست‌وجو دیده نمی‌شود."
                    }
                },
                onSetApproved = { id, approved ->
                    adminEntries = AdminBusinessStore.setApproved(context, id, approved)
                    feedback = if (approved) "تأیید شد و در جست‌وجو آمد." else "از جست‌وجو پنهان شد."
                },
                osmApprovedIds = osmApprovedIds,
                osmHiddenIds = osmHiddenIds,
                onOsmSetApproved = { id, approved ->
                    osmApprovedIds = OsmReviewStore.setApproved(context, id, approved)
                    osmHiddenIds = OsmReviewStore.hiddenIds(context)
                    feedback = if (approved) "کسب‌وکار OpenStreetMap تأیید شد." else "تأیید آن برداشته شد و دوباره تأییدنشده است."
                },
                onOsmSetHidden = { id, hidden ->
                    osmHiddenIds = OsmReviewStore.setHidden(context, id, hidden)
                    feedback = if (hidden) "از جست‌وجو پنهان شد." else "دوباره در جست‌وجو دیده می‌شود."
                }
            )
        }

        // فیلترهای موجود، فشرده و در یک ردیف قابل پیمایش.
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = filter.selectedCategory == null && query.isBlank(),
                    onClick = { filter = BusinessSearchFilter(); query = ""; selectedTile = null },
                    label = { Text("همه دسته‌ها", fontSize = 12.sp) }
                )
            }
            item {
                FilterChip(
                    selected = filter.onlyDiscount,
                    onClick = { filter = filter.copy(onlyDiscount = !filter.onlyDiscount) },
                    label = { Text("فقط دارای تخفیف", fontSize = 12.sp) }
                )
            }
            item {
                FilterChip(
                    selected = filter.onlyOpenNow,
                    onClick = { filter = filter.copy(onlyOpenNow = !filter.onlyOpenNow) },
                    label = { Text("باز در ساعت فعلی", fontSize = 12.sp) }
                )
            }
            item {
                FilterChip(
                    selected = filter.sortByNearest,
                    onClick = { filter = filter.copy(sortByNearest = !filter.sortByNearest) },
                    label = { Text("نزدیک‌ترین", fontSize = 12.sp) }
                )
            }
            item {
                FilterChip(
                    selected = filter.onlyHighRating,
                    onClick = { filter = filter.copy(onlyHighRating = !filter.onlyHighRating) },
                    label = { Text("امتیاز بالا", fontSize = 12.sp) }
                )
            }
            item {
                FilterChip(
                    selected = filter.onlyVip,
                    onClick = { filter = filter.copy(onlyVip = !filter.onlyVip) },
                    label = { Text("فقط VIP", fontSize = 12.sp) }
                )
            }
        }

        if (feedback != null) {
            Text(
                feedback.orEmpty(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Nava.PrimaryContainer
            )
        }

        val visibleResults = if (showFavoritesOnly) {
            results.filter { it.business.id in favoriteIds }
        } else {
            results
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (showLab) "نتایج آزمایشگاه نمایشی" else "کشف کسب‌وکارها",
                    fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = AuroraPalette.Text
                )
                Text(
                    "${LocalBusinessSearchOps.toPersianDigits(visibleResults.size.toString())} مورد" +
                        if (showLab) " ساختگی" else " منبع‌دار در شهر همدان",
                    fontSize = 11.sp, color = AuroraPalette.Muted
                )
            }
            Box(
                Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(13.dp))
                    .background(if (showFavoritesOnly) AuroraPalette.Raised else AuroraPalette.Panel)
                    .border(1.dp, if (showFavoritesOnly) AuroraPalette.Gold
                        else Color(0xFFBCA2ED).copy(alpha = 0.36f), RoundedCornerShape(13.dp))
                    .clickable { showFavoritesOnly = !showFavoritesOnly }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text("♡ ذخیره‌ها", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AuroraPalette.Text)
            }
            Box(
                Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(13.dp))
                    .background(if (!showFavoritesOnly) AuroraPalette.Raised else AuroraPalette.Panel)
                    .border(1.dp, if (!showFavoritesOnly) AuroraPalette.Gold
                        else Color(0xFFBCA2ED).copy(alpha = 0.36f), RoundedCornerShape(13.dp))
                    .clickable { showFavoritesOnly = false }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text("همه", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AuroraPalette.Text)
            }
        }
        if (!showLab) {
            Text(
                "منبع داده‌های عمومی: OpenStreetMap (ODbL)؛ تا بررسی ادمین «تأییدنشده» است. تصویرها عمومی صنف‌اند، نه عکس کسب‌وکار.",
                fontSize = 10.sp, color = AuroraPalette.Muted
            )
        }

        if (visibleResults.isEmpty()) {
            val suggestion = remember(refX, refY, query, filter) {
                LocalBusinessSearchOps.emptySuggestion(
                    allBusinesses, refX, refY, query, filter
                )
            }
            Column(
                Modifier.fillMaxWidth().navaGlass(20).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    if (showFavoritesOnly) "هنوز کسب‌وکاری ذخیره نشده است" else "نتیجه‌ای پیدا نشد",
                    fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AuroraPalette.Gold
                )
                Text(
                    if (showFavoritesOnly) {
                        "از صفحه هر کسب‌وکار، «ذخیره کسب‌وکار» را بزنید؛ فقط روی همین گوشی می‌ماند."
                    } else {
                        suggestion.messageFa
                    },
                    fontSize = 13.sp, color = AuroraPalette.Muted
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    suggestion.suggestedNeighborhood?.let { n ->
                        OutlinedButton(onClick = {
                            selectedNeighborhood = n
                            customMapPoint = null
                            usingTemporaryCurrentLocation = false
                            query = ""
                            filter = BusinessSearchFilter()
                            selectedTile = null
                            showFavoritesOnly = false
                        }) {
                            Text("نمایش در ${n.nameFa}", fontSize = 12.sp, color = Nava.Primary)
                        }
                    }
                    suggestion.suggestedCategory?.let { cat ->
                        OutlinedButton(onClick = {
                            query = ""
                            filter = BusinessSearchFilter(selectedCategory = cat)
                            showFavoritesOnly = false
                        }) {
                            Text("دسته ${cat.titleFa}", fontSize = 12.sp, color = Nava.PrimaryContainer)
                        }
                    }
                }
            }
        } else {
            visibleResults.take(visibleCount).forEach { ranked ->
                BusinessCard(
                    ranked = ranked,
                    isFavorite = ranked.business.id in favoriteIds,
                    onClick = { selectedBusiness = ranked.business }
                )
            }
            if (visibleResults.size > visibleCount) {
                OutlinedButton(
                    onClick = { visibleCount += 4 },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(
                        "موارد بیشتر (${LocalBusinessSearchOps.toPersianDigits((visibleResults.size - visibleCount).toString())} مورد دیگر)",
                        fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AuroraPalette.Gold
                    )
                }
            }
        }

        if (showLab) Column(
            Modifier.fillMaxWidth().navaGlass(22).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "کاتالوگ آزمایشگاه محله هوشمند (ساختگی و نمایشی)",
                fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Nava.Primary
            )
            Text(
                "پنج مغازه و پنجاه کالا/خدمت ساختگی؛ قیمت‌ها نمایشی‌اند، پیشنهاد منقضی نشان داده نمی‌شود " +
                    "و خرید آزمایشی فقط در دفتر امتیاز باشگاه QR روی همین گوشی ثبت می‌شود.",
                fontSize = 12.sp, color = Nava.OnSurfaceVariant
            )
            if (catalogHits.isEmpty()) {
                Text(
                    "در کاتالوگ ساختگی کالایی با این شرط و بودجه پیدا نشد.",
                    fontSize = 12.sp, color = Nava.OnSurfaceVariant
                )
            }
            catalogHits.forEach { hit ->
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(Nava.SurfaceContainer.copy(alpha = 0.55f)).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "${hit.item.titleFa} — ${hit.shopNameFa}",
                        fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface
                    )
                    Text(
                        "قیمت نمایشی: ${LocalBusinessSearchOps.toPersianDigits(hit.item.priceToman.toString())} تومان" +
                            if (hit.activeOffers.isNotEmpty()) {
                                " • پیشنهاد فعال: ${hit.activeOffers.first().titleFa} (${LocalBusinessSearchOps.toPersianDigits(hit.activeOffers.first().discountPercent.toString())}٪)"
                            } else {
                                " • پیشنهاد فعالی ندارد"
                            },
                        fontSize = 12.sp, color = Nava.OnSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            val customer = ir.baios.toolbox.club.SmartQrLoyaltyOps.pilotCustomers.first().id
                            val now = System.currentTimeMillis()
                            val joined = ir.baios.toolbox.club.SmartQrLoyaltyOps.join(
                                ir.baios.toolbox.club.LoyaltyState(), hit.item.shopId, customer,
                                "nb-ui-join-${hit.item.shopId}-$now", now
                            ).state
                            val bought = NeighborhoodSmartOps.trialCheckout(
                                joined, customer, hit.item.id, "nb-ui-buy-${hit.item.id}-$now", now
                            )
                            catalogFeedback = if (bought.ok) {
                                "خرید آزمایشی «${hit.item.titleFa}» در دفتر امتیاز باشگاه QR ثبت شد؛ موجودی امتیاز: " +
                                    LocalBusinessSearchOps.toPersianDigits(
                                        bought.state.balance(hit.item.shopId, customer).toString()
                                    )
                            } else {
                                "خرید آزمایشی ثبت نشد؛ هیچ پرداخت یا سفارش واقعی انجام نشد."
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("خرید آزمایشی و ثبت امتیاز QR", fontSize = 12.sp, color = Nava.Primary)
                    }
                }
            }
            catalogFeedback?.let {
                Text(it, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Nava.PrimaryContainer)
            }
        }

        Spacer(Modifier.height(8.dp))
    }

    if (showLocationConsent) {
        AlertDialog(
            onDismissRequest = { showLocationConsent = false },
            containerColor = Nava.SurfaceLow,
            titleContentColor = Nava.Primary,
            textContentColor = Nava.OnSurface,
            title = { Text("اجازه استفاده موقت از موقعیت", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "در این نسخه عمومی مجوز GPS روی گوشی فعال نیست و هیچ موقعیتی ذخیره یا به سرور ارسال نمی‌شود. با تأیید شما فقط یک موقعیت موقت و نمایشی در محدوده مرکز همدان برای محاسبه فاصله تقریبی در همین صفحه استفاده می‌شود."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    usingTemporaryCurrentLocation = true
                    customMapPoint = 0.50f to 0.45f
                    showLocationConsent = false
                    feedback = "موقعیت موقت نمایشی (بدون ذخیره یا ارسال) فعال شد."
                }) {
                    Text("موافقم (فقط در همین صفحه)", color = Nava.PrimaryContainer, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationConsent = false }) {
                    Text("انصراف", color = Nava.OnSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun HamedanDemoMap(
    refX: Float,
    refY: Float,
    onPickPoint: (Float, Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "نقشه نمایشی همدان — برای انتخاب موقعیت روی نقشه ضربه بزنید (آفلاین و نمایشی)",
            fontSize = 11.sp,
            color = Nava.OnSurfaceVariant
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF141838))
                .border(1.dp, Nava.OutlineVariant, RoundedCornerShape(16.dp))
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val nx = (offset.x / size.width.toFloat()).coerceIn(0.05f, 0.95f)
                        val ny = (offset.y / size.height.toFloat()).coerceIn(0.05f, 0.95f)
                        onPickPoint(nx, ny)
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // Subtle grid lines.
                for (i in 1..4) {
                    val x = w * i / 5f
                    val y = h * i / 5f
                    drawLine(Color.White.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                    drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                }
                // Neighborhood demo dots.
                HamedanDemoData.neighborhoods.forEach { n ->
                    drawCircle(
                        color = Color(0xFFFFD580).copy(alpha = 0.55f),
                        radius = 6.dp.toPx(),
                        center = Offset(n.x * w, n.y * h)
                    )
                }
                // Selected reference point.
                drawCircle(
                    color = Color(0xFFD9F875),
                    radius = 9.dp.toPx(),
                    center = Offset(refX * w, refY * h)
                )
            }
        }
    }
}

/** نگاشت کلید تصویر صنف دات به منبع برداری محلی؛ بدون داده خصوصی. */
private fun cityArtRes(business: LocalBusiness): Int = when (business.cityArtKey()) {
    "city_carpet" -> R.drawable.city_carpet
    "city_medical" -> R.drawable.city_medical
    "city_clinic" -> R.drawable.city_clinic
    "city_lab" -> R.drawable.city_lab
    "city_clothes" -> R.drawable.city_clothes
    "city_children" -> R.drawable.city_children
    "city_women" -> R.drawable.city_women
    "city_men" -> R.drawable.city_men
    "city_shoes" -> R.drawable.city_shoes
    "city_food" -> R.drawable.city_food
    "city_traditional" -> R.drawable.city_traditional
    "city_fastfood" -> R.drawable.city_fastfood
    "city_soup" -> R.drawable.city_soup
    "city_beauty" -> R.drawable.city_beauty
    "city_repair" -> R.drawable.city_repair
    "city_home_services" -> R.drawable.city_home_services
    "city_education" -> R.drawable.city_education
    else -> R.drawable.city_storefront
}

private fun shortVerificationFa(business: LocalBusiness): String = when {
    business.isDemo -> "نمایشی"
    business.verificationLabelFa?.contains("تأییدنشده") == true -> "منبع عمومی • تأییدنشده"
    business.verificationLabelFa != null -> business.verificationLabelFa
    else -> "منبع‌دار"
}

/**
 * کارت افقی فشرده قفل تصویری دات: حدود ۱۰۵dp، تصویر صنف ۷۶×۷۸ در راست،
 * نام و صنف/محله و توضیح کوتاه و یک نشان اعتبار؛ جزئیات فقط در صفحه اختصاصی.
 */
@Composable
private fun BusinessCard(
    ranked: RankedBusiness,
    isFavorite: Boolean,
    onClick: () -> Unit
) {
    val b = ranked.business
    Row(
        Modifier.fillMaxWidth().heightIn(min = 105.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF211E42), Color(0xFF252B43))))
            .border(1.dp, Color(0xFFBCA2ED).copy(alpha = 0.36f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Box(
            Modifier.size(width = 76.dp, height = 78.dp).clip(RoundedCornerShape(15.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF42345B), Color(0xFF161B36))))
                .border(1.dp, Color(0xFFBCA2ED).copy(alpha = 0.36f), RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painterResource(cityArtRes(b)),
                contentDescription = b.imageLabelFa ?: b.category.genericImageLabelFa(),
                modifier = Modifier.size(width = 72.dp, height = 66.dp),
                contentScale = ContentScale.Fit
            )
            Text(
                "تصویر صنف", fontSize = 8.sp, color = AuroraPalette.Text,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .clip(RoundedCornerShape(7.dp))
                    .background(AuroraPalette.Ink.copy(alpha = 0.85f))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                b.nameFa + if (isFavorite) "  ♡" else "",
                fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AuroraPalette.Text,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Text(
                "${b.category.titleFa} • ${b.neighborhoodNameFa}",
                fontSize = 12.sp, color = AuroraPalette.Muted,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                b.descriptionFa,
                fontSize = 12.sp, color = AuroraPalette.Muted,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Text(
                shortVerificationFa(b),
                fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF70E2CC),
                modifier = Modifier.clip(RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFF70E2CC).copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Text("‹", fontSize = 26.sp, color = AuroraPalette.Gold, modifier = Modifier.width(22.dp))
    }
}

@Composable
private fun NavigationChoiceDialog(
    business: LocalBusiness,
    onDismiss: () -> Unit,
    onChoose: (NavigationApp) -> Unit
) {
    val destination = BusinessNavigationOps.destinationFor(business)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Nava.SurfaceLow,
        titleContentColor = Nava.Primary,
        textContentColor = Nava.OnSurface,
        title = { Text("مسیریابی تا ${business.nameFa}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "برنامه مسیریابی را انتخاب کنید. مسیر از موقعیت فعلی شما در همان برنامه ساخته می‌شود؛ بایوس موقعیت شما را نمی‌خواند، ذخیره نمی‌کند و ارسال نمی‌کند."
                )
                Text(
                    if (destination.isApproximateDemo) {
                        "مختصات دقیق این کسب‌وکار ثبت نشده است؛ مقصد مرکز تقریبی ${destination.labelFa} در شهر همدان است و نشانی منبع در صفحه کسب‌وکار دیده می‌شود."
                    } else {
                        "مقصد، مختصات ثبت‌شده همین کسب‌وکار در OpenStreetMap است: ${destination.labelFa}. اطلاعات تا بررسی ادمین تأییدنشده است."
                    },
                    fontSize = 12.sp,
                    color = Nava.OnSurfaceVariant
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onChoose(NavigationApp.BALAD) },
                        colors = ButtonDefaults.buttonColors(containerColor = Nava.PrimaryContainer),
                        modifier = Modifier.weight(1f)
                    ) { Text("بلد", fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { onChoose(NavigationApp.NESHAN) },
                        colors = ButtonDefaults.buttonColors(containerColor = Nava.PrimaryContainer),
                        modifier = Modifier.weight(1f)
                    ) { Text("نشان", fontWeight = FontWeight.Bold) }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = Nava.OnSurfaceVariant) }
        }
    )
}

@Composable
private fun BusinessDetailView(
    business: LocalBusiness,
    distanceKm: Double?,
    isOpenNow: Boolean,
    isFavorite: Boolean,
    isReminder: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleReminder: () -> Unit,
    onNavigate: () -> Unit
) {
    var confirmFav by remember { mutableStateOf(false) }
    var showCorrection by remember { mutableStateOf(false) }
    var correctionText by remember { mutableStateOf("") }
    var confirmRem by remember { mutableStateOf(false) }
    var chatInput by remember { mutableStateOf("") }
    var chatHistory by remember {
        mutableStateOf(
            listOf(
                DigitalChatMessage(
                    fromUser = false,
                    textFa = if (business.isDemo) {
                        "سلام! من کارمند دیجیتال ${business.nameFa} هستم. نام کالا یا خدمت را بنویس یا بگو تا موجودی و قیمت نمایشی (غیرقطعی) اعلام شود."
                    } else {
                        "برای ${business.nameFa} هنوز کاتالوگ، موجودی یا قیمت تأییدشده‌ای ثبت نشده است؛ چیزی حدس زده یا ارسال نمی‌شود."
                    }
                )
            )
        )
    }
    var feedback by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val chatSpeechCapture = remember(business.id) {
        SpeechCapture(
            context = context,
            onResult = { spoken ->
                val reply = LocalBusinessSearchOps.replyFromDigitalEmployee(business, spoken)
                chatHistory = chatHistory + DigitalChatMessage(true, spoken) + DigitalChatMessage(false, reply)
            },
            onStatus = { feedback = it },
            onError = { feedback = it },
        )
    }
    DisposableEffect(chatSpeechCapture) { onDispose { chatSpeechCapture.destroy() } }
    val chatMicPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) chatSpeechCapture.start("کالای درخواستی را بگویید")
        else feedback = "برای گفتار، اجازه میکروفون لازم است؛ متن را بنویسید."
    }
    fun launchChatVoice() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            chatSpeechCapture.start("کالای درخواستی را بگویید")
        } else {
            chatMicPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(16.dp))
                    .background(AuroraPalette.Panel)
                    .border(1.dp, Color(0xFFBCA2ED).copy(alpha = 0.36f), RoundedCornerShape(16.dp))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Text("›", fontSize = 26.sp, color = AuroraPalette.Gold)
            }
            Column(Modifier.weight(1f)) {
                Text("جزئیات کسب‌وکار", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                    color = AuroraPalette.Text)
                Text("شهر هوشمند من • همدان", fontSize = 11.sp, color = Color(0xFF70E2CC))
            }
            Text(
                "⌖ همدان", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AuroraPalette.Gold,
                modifier = Modifier.clip(RoundedCornerShape(14.dp))
                    .background(AuroraPalette.Panel)
                    .border(1.dp, Color(0xFFBCA2ED).copy(alpha = 0.36f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }

        BusinessIllustration(business = business, heightDp = 175)

        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(21.dp))
                .background(AuroraPalette.Panel)
                .border(1.dp, Color(0xFFBCA2ED).copy(alpha = 0.36f), RoundedCornerShape(21.dp))
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(business.nameFa, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold,
                color = AuroraPalette.Text)
            Text(
                "${business.category.titleFa} • ${business.neighborhoodNameFa} • همدان",
                fontSize = 13.sp, color = AuroraPalette.Muted
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    shortVerificationFa(business),
                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AuroraPalette.Gold,
                    modifier = Modifier.clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFF382D42))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
                if (business.isVip) {
                    Text(
                        "VIP • تبلیغاتی", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        color = AuroraPalette.Gold,
                        modifier = Modifier.clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF382D42))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(business.descriptionFa, fontSize = 13.sp, lineHeight = 21.sp,
                color = AuroraPalette.Muted)
        }

        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(21.dp))
                .background(AuroraPalette.Panel.copy(alpha = 0.72f))
                .border(1.dp, Color(0xFFBCA2ED).copy(alpha = 0.36f), RoundedCornerShape(21.dp))
                .padding(horizontal = 15.dp, vertical = 4.dp)
        ) {
            DetailInfoRow(
                "⌖", "نشانی اعلام‌شده",
                (business.addressLabelFa ?: "نشانی دقیق در منبع ثبت نشده است؛ حدس زده نمی‌شود.") +
                    if (distanceKm != null) " • ${LocalBusinessSearchOps.formatDistanceLabelFa(business, distanceKm)}" else ""
            )
            DetailInfoRow(
                "☎", "تلفن تجاری در منبع",
                business.phoneLabelFa ?: "تلفن تأییدشده‌ای ثبت نشده است؛ شماره‌ای ساخته نمی‌شود."
            )
            val activeOffersNow = business.activeOffers(System.currentTimeMillis())
            DetailInfoRow(
                "◷", "ساعت کاری و پیشنهاد",
                (if (business.openHour < 0) {
                    "ساعت کاری: ${business.hoursLabelFa}"
                } else {
                    "ساعت کاری: ${business.hoursLabelFa} (${if (isOpenNow) "الان باز" else "الان بسته"})"
                }) + if (activeOffersNow.isNotEmpty()) {
                    " • پیشنهاد فعال: ${activeOffersNow.first().titleFa}"
                } else {
                    " • پیشنهاد فعال ثبت نشده است"
                }
            )
            DetailInfoRow(
                "✦", "باشگاه مشتریان",
                if (business.isDemo) {
                    "در آزمایشگاه نمایشی، دفتر امتیاز باشگاه QR روی همین گوشی قابل آزمون است."
                } else {
                    "اتصال باشگاه این کسب‌وکار هنوز فعال نیست؛ عضویتی ساخته نمی‌شود."
                },
                last = true
            )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp))
                    .background(if (isFavorite) AuroraPalette.Gold else AuroraPalette.Lime)
                    .clickable { confirmFav = true }
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (isFavorite) "ذخیره شد" else "ذخیره کسب‌وکار",
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AuroraPalette.Ink
                )
            }
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp))
                    .background(AuroraPalette.Panel)
                    .border(1.dp, Color(0xFFBCA2ED).copy(alpha = 0.36f), RoundedCornerShape(16.dp))
                    .clickable { showCorrection = true }
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("اصلاح اطلاعات", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    color = AuroraPalette.Text)
            }
        }

        SourceValidityBlock(business = business, compact = false)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { confirmRem = true }, modifier = Modifier.weight(1f)) {
                Text(
                    if (isReminder) "یادآوری ✓" else "یادآوری (روی گوشی)",
                    fontSize = 12.sp, color = Nava.PrimaryContainer
                )
            }
            OutlinedButton(onClick = onNavigate, modifier = Modifier.weight(1f)) {
                Text("مسیریابی با بلد یا نشان", fontSize = 12.sp, color = Nava.Primary)
            }
        }
        if (feedback != null) {
            Text(feedback.orEmpty(), fontSize = 12.sp, color = Nava.PrimaryContainer,
                fontWeight = FontWeight.Bold)
        }

        // Offers & Demo QR
        Column(
            Modifier.fillMaxWidth().navaGlass(22).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(if (business.isDemo) "پیشنهادها و کد تخفیف یک‌بارمصرف (نمایشی)" else "پیشنهادهای فعال", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
            val activeOffers = business.activeOffers(System.currentTimeMillis())
            if (activeOffers.isEmpty()) {
                Text(
                    "پیشنهاد فعال و دارای اعتبار زمانی معلوم برای این کسب‌وکار ثبت نشده است.",
                    fontSize = 12.sp,
                    color = Nava.OnSurfaceVariant
                )
            } else {
                activeOffers.forEach { offer ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "${offer.titleFa} — ${LocalBusinessSearchOps.toPersianDigits(offer.discountPercent.toString())}٪ تخفیف${if (offer.isDemo) " (نمایشی)" else ""}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Nava.PrimaryContainer
                        )
                        Text(
                            "کد یک‌بارمصرف نمایشی: ${offer.code} • اعتبار: ${offer.expiresFa}",
                            fontSize = 12.sp,
                            color = Nava.OnSurface
                        )
                        DemoQrBox(seed = offer.code)
                        Text("نمایشی — این کد و QR واقعی نیستند و قابلیت استفاده ندارند.", fontSize = 11.sp, color = Nava.OnSurfaceVariant)
                    }
                }
            }
        }

        // Digital employee chat
        Column(
            Modifier.fillMaxWidth().navaGlass(22).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(if (business.isDemo) "گفت‌وگو با کارمند دیجیتال (نمایشی)" else "کارمند دیجیتال کسب‌وکار", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
            Text(
                if (business.isDemo) {
                    "نمایشی — هیچ پیام واقعی، تماس، سفارش، پرداخت یا ارسال به مغازه/سرور وجود ندارد و قیمت‌ها قطعی نیستند."
                } else {
                    "تا ثبت کاتالوگ تأییدشده، موجودی و قیمت اعلام نمی‌شود و هیچ پیام، تماس یا سفارشی ارسال نمی‌شود."
                },
                fontSize = 11.sp,
                color = Nava.OnSurfaceVariant
            )
            chatHistory.forEach { msg ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (msg.fromUser) Nava.SurfaceHigh.copy(alpha = 0.8f)
                            else Nava.SurfaceContainer.copy(alpha = 0.65f)
                        )
                        .padding(10.dp)
                ) {
                    Text(
                        if (msg.fromUser) "شما:" else "کارمند دیجیتال (نمایشی):",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (msg.fromUser) Nava.Primary else Nava.PrimaryContainer
                    )
                    Text(msg.textFa, fontSize = 12.sp, color = Nava.OnSurface)
                }
            }
            OutlinedTextField(
                value = chatInput,
                onValueChange = { chatInput = it },
                label = { Text("نام کالای درخواستی را بنویسید") },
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val trimmed = chatInput.trim()
                        if (trimmed.isNotEmpty()) {
                            val reply = LocalBusinessSearchOps.replyFromDigitalEmployee(business, trimmed)
                            chatHistory = chatHistory + DigitalChatMessage(true, trimmed) + DigitalChatMessage(false, reply)
                            chatInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Nava.PrimaryContainer,
                        contentColor = Nava.OnPrimaryContainer
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (business.isDemo) "ارسال نمایشی" else "پرسش", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { launchChatVoice() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("گفتار", color = Nava.Primary)
                }
            }
        }

        // Demo reviews
        Column(
            Modifier.fillMaxWidth().navaGlass(22).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                if (business.reviewCount > 0) {
                    "امتیاز و نظرها (${LocalBusinessSearchOps.formatRatingFa(business.rating)} — نمایشی)"
                } else {
                    "امتیاز و نظرها"
                },
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Nava.Primary
            )
            if (business.reviews.isEmpty()) {
                Text("امتیاز یا نظری برای این کسب‌وکار ثبت نشده است.", fontSize = 12.sp, color = Nava.OnSurfaceVariant)
            }
            business.reviews.forEach { rev ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        "${rev.authorFa} • ${LocalBusinessSearchOps.toPersianDigits(rev.stars.toString())} ستاره (نمایشی)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.PrimaryContainer
                    )
                    Text(rev.commentFa, fontSize = 12.sp, color = Nava.OnSurface)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }

    if (showCorrection) {
        AlertDialog(
            onDismissRequest = { showCorrection = false },
            containerColor = Nava.SurfaceLow,
            titleContentColor = Nava.Primary,
            textContentColor = Nava.OnSurface,
            title = { Text("اصلاح اطلاعات", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اصلاح شما فقط روی همین گوشی ثبت می‌شود و به مغازه یا سرور ارسال نمی‌شود.")
                    OutlinedTextField(
                        value = correctionText,
                        onValueChange = { correctionText = it },
                        label = { Text("اصلاح درست چیست؟") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    feedback = if (correctionText.isBlank()) {
                        "اصلاحی نوشته نشد؛ چیزی ثبت نشد."
                    } else {
                        "اصلاح اطلاعات روی همین گوشی ثبت شد؛ ارسال بیرونی انجام نشد."
                    }
                    correctionText = ""
                    showCorrection = false
                }) {
                    Text("ثبت روی گوشی", color = Nava.PrimaryContainer, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCorrection = false }) {
                    Text("انصراف", color = Nava.OnSurfaceVariant)
                }
            }
        )
    }

    if (confirmFav) {
        AlertDialog(
            onDismissRequest = { confirmFav = false },
            containerColor = Nava.SurfaceLow,
            titleContentColor = Nava.Primary,
            textContentColor = Nava.OnSurface,
            title = { Text(if (isFavorite) "حذف از علاقه‌مندی‌ها" else "افزودن به علاقه‌مندی‌ها", fontWeight = FontWeight.Bold) },
            text = { Text("این تغییر فقط روی همین گوشی ذخیره می‌شود.") },
            confirmButton = {
                TextButton(onClick = {
                    onToggleFavorite()
                    feedback = if (isFavorite) "از علاقه‌مندی‌های محلی حذف شد." else "به علاقه‌مندی‌های محلی اضافه شد."
                    confirmFav = false
                }) {
                    Text("تأیید", color = Nava.PrimaryContainer, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmFav = false }) { Text("انصراف", color = Nava.OnSurfaceVariant) }
            }
        )
    }

    if (confirmRem) {
        AlertDialog(
            onDismissRequest = { confirmRem = false },
            containerColor = Nava.SurfaceLow,
            titleContentColor = Nava.Primary,
            textContentColor = Nava.OnSurface,
            title = { Text(if (isReminder) "حذف یادآوری محلی" else "ثبت یادآوری محلی", fontWeight = FontWeight.Bold) },
            text = { Text("یادآوری فقط روی همین گوشی ثبت می‌شود و هیچ پیام یا ارسال بیرونی ندارد.") },
            confirmButton = {
                TextButton(onClick = {
                    onToggleReminder()
                    feedback = if (isReminder) "یادآوری محلی حذف شد." else "یادآوری محلی روی گوشی ثبت شد."
                    confirmRem = false
                }) {
                    Text("تأیید", color = Nava.PrimaryContainer, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRem = false }) { Text("انصراف", color = Nava.OnSurfaceVariant) }
            }
        )
    }
}

@Composable
private fun DetailInfoRow(iconFa: String, titleFa: String, bodyFa: String, last: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(13.dp))
                .background(Color(0xFF382D42)),
            contentAlignment = Alignment.Center
        ) {
            Text(iconFa, fontSize = 18.sp, color = AuroraPalette.Gold)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titleFa, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AuroraPalette.Text)
            Text(bodyFa, fontSize = 12.sp, lineHeight = 19.sp, color = AuroraPalette.Muted)
        }
    }
    if (!last) {
        Box(Modifier.fillMaxWidth().height(1.dp)
            .background(Color(0xFFBCA2ED).copy(alpha = 0.20f)))
    }
}

@Composable
private fun DemoQrBox(seed: String) {
    val matrix = remember(seed) { LocalBusinessSearchOps.demoQrMatrix(seed, size = 15) }
    Box(
        Modifier
            .size(120.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White)
            .padding(8.dp)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val n = matrix.size
            val cell = size.width / n.toFloat()
            for (r in 0 until n) {
                for (c in 0 until n) {
                    if (matrix[r][c]) {
                        drawRect(
                            color = Color(0xFF10132D),
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell, cell)
                        )
                    }
                }
            }
        }
    }
}


/**
 * قفل تصویری دات — شهر هوشمند من: هیرو حدود ۱۶۱dp با تصویرسازی اصیل همدان،
 * کاشی‌های تصویری صنف و تصویر بزرگ جزئیات. تصویرها عمومی‌اند؛
 * عکس یا لوگوی کسب‌وکار واقعی وانمود نمی‌شوند.
 */
@Composable
private fun AuroraCityHero(labMode: Boolean) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 161.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF302751), Color(0xFF28284D), Color(0xFF174A52))
                )
            )
            .border(1.dp, Color(0xFFBCA2ED).copy(alpha = 0.36f), RoundedCornerShape(26.dp))
            .padding(horizontal = 15.dp, vertical = 17.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("◆ شهر من، انتخاب من", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    color = AuroraPalette.Gold)
                Text(
                    if (labMode) "آزمایشگاه نمایشی" else "همدان را دوباره کشف کن",
                    fontSize = 21.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold,
                    color = AuroraPalette.Text
                )
                Text(
                    if (labMode) "داده ساختگی جدا از شهر واقعی است."
                    else "مغازه‌ها و خدمات شهر را در یک نگاه پیدا کن.",
                    fontSize = 11.sp, lineHeight = 18.sp, color = AuroraPalette.Muted
                )
            }
            Image(
                painterResource(R.drawable.city_cityscape),
                contentDescription = "تصویرسازی شهر همدان و کوه الوند، نه نقشه",
                modifier = Modifier.width(162.dp).height(159.dp),
                contentScale = ContentScale.Fit
            )
        }
        Text(
            "تصویرسازی شهر", fontSize = 9.sp, color = AuroraPalette.Text,
            modifier = Modifier.align(Alignment.BottomStart)
                .clip(RoundedCornerShape(8.dp))
                .background(AuroraPalette.Ink.copy(alpha = 0.66f))
                .padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun CityCategoryTile(
    labelFa: String,
    artRes: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier.heightIn(min = 84.dp).clip(RoundedCornerShape(18.dp))
            .background(if (selected) AuroraPalette.Raised else Color(0xFF25213E))
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) AuroraPalette.Gold else Color(0xFFBCA2ED).copy(alpha = 0.36f),
                RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painterResource(artRes), contentDescription = null,
            modifier = Modifier.size(width = 46.dp, height = 40.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.height(4.dp))
        Text(
            labelFa, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AuroraPalette.Text,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BusinessIllustration(business: LocalBusiness, heightDp: Int) {
    Box(
        Modifier.fillMaxWidth().height(heightDp.dp).clip(RoundedCornerShape(26.dp))
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF73568D), Color(0xFF302756), Color(0xFF141932))
                )
            )
            .border(1.dp, Color(0xFFBCA2ED).copy(alpha = 0.36f), RoundedCornerShape(26.dp)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painterResource(cityArtRes(business)),
            contentDescription = business.imageLabelFa ?: business.category.genericImageLabelFa(),
            modifier = Modifier.size(width = 180.dp, height = 145.dp),
            contentScale = ContentScale.Fit
        )
        Text(
            "تصویر گرافیکی صنف، نه عکس واقعی", fontSize = 10.sp, color = AuroraPalette.Text,
            modifier = Modifier.align(Alignment.BottomEnd).padding(9.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(AuroraPalette.Ink.copy(alpha = 0.66f))
                .padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun SourceValidityBlock(business: LocalBusiness, compact: Boolean) {
    val uriHandler = LocalUriHandler.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(AuroraPalette.Lowest.copy(alpha = 0.58f))
            .border(0.8.dp, AuroraPalette.Rim.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            "منبع و اعتبار اطلاعات",
            fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AuroraPalette.Gold
        )
        Text(
            business.sourceLabelFa ?: if (business.isDemo) {
                "منبع: داده ساختگی آزمایشگاه بایوس"
            } else {
                "منبع ثبت نشده است"
            },
            fontSize = 11.sp, color = AuroraPalette.Muted
        )
        Text(
            business.sourceDateLabelFa ?: "تاریخ منبع ثبت نشده است",
            fontSize = 11.sp, color = AuroraPalette.Muted
        )
        Text(
            business.reviewDateLabelFa ?: business.checkedLabelFa ?: "تاریخ بررسی ثبت نشده است",
            fontSize = 11.sp, color = AuroraPalette.Muted
        )
        Text(
            "وضعیت اعتبار: ${business.verificationLabelFa ?: BUSINESS_SEARCH_DEMO_LABEL}",
            fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AuroraPalette.Lime
        )
        if (!compact) {
            Text(
                "نشانی: ${business.addressLabelFa ?: "ثبت نشده است"}",
                fontSize = 11.sp, color = AuroraPalette.Muted
            )
            Text(
                "تلفن: ${business.phoneLabelFa ?: "ثبت نشده و حدس زده نمی‌شود"}",
                fontSize = 11.sp, color = AuroraPalette.Muted
            )
            Text(
                LocalBusinessSearchOps.formatRatingLabelFa(business),
                fontSize = 11.sp, color = AuroraPalette.Muted
            )
        }
        business.sourceUrl?.let { url ->
            TextButton(onClick = { runCatching { uriHandler.openUri(url) } }) {
                Text("مشاهده پیوند منبع", fontSize = 11.sp, color = AuroraPalette.Cyan)
            }
        }
    }
}

@Composable
private fun AdminRegistrationPanel(
    entries: List<AdminBusinessEntry>,
    onAdd: (AdminBusinessEntry) -> Unit,
    onSetApproved: (String, Boolean) -> Unit,
    osmApprovedIds: Set<String>,
    osmHiddenIds: Set<String>,
    onOsmSetApproved: (String, Boolean) -> Unit,
    onOsmSetHidden: (String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var offer by remember { mutableStateOf("") }
    var discount by remember { mutableStateOf("") }
    var photoLabel by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(BusinessCategory.FOOD) }
    var neighborhood by remember { mutableStateOf(HamedanDemoData.neighborhoods.first()) }
    var isVip by remember { mutableStateOf(false) }
    var approved by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var osmReviewQuery by remember { mutableStateOf("") }

    @Composable
    fun fieldColors() = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Nava.OnSurface,
        unfocusedTextColor = Nava.OnSurface,
        focusedBorderColor = Nava.Primary,
        unfocusedBorderColor = Nava.OutlineVariant,
        focusedLabelColor = Nava.Primary,
        unfocusedLabelColor = Nava.OnSurfaceVariant,
        cursorColor = Nava.Primary
    )

    Column(
        Modifier.fillMaxWidth().navaGlass(22).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "ثبت کسب‌وکار توسط ادمین",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Nava.Primary
        )
        Text(
            "ثبت و تأیید فقط روی همین گوشی است. نمونه تأییدشده در جست‌وجوی مشتری همین گوشی دیده می‌شود؛ هیچ داده‌ای به سرور ارسال نمی‌شود. سه نمونه تستی از قبل ثبت و تأیید شده‌اند.",
            fontSize = 12.sp,
            color = Nava.OnSurfaceVariant
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("نام کسب‌وکار") },
            singleLine = true,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Text("دسته کسب‌وکار", fontSize = 13.sp, color = Nava.OnSurface)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(BusinessCategory.entries, key = { it.name }) { item ->
                FilterChip(
                    selected = category == item,
                    onClick = { category = item },
                    label = { Text(item.titleFa, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Nava.PrimaryContainer,
                        selectedLabelColor = Nava.OnPrimaryContainer,
                        labelColor = Nava.OnSurface
                    )
                )
            }
        }
        Text("محله و موقعیت در همدان", fontSize = 13.sp, color = Nava.OnSurface)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(HamedanDemoData.neighborhoods, key = { it.id }) { item ->
                FilterChip(
                    selected = neighborhood.id == item.id,
                    onClick = { neighborhood = item },
                    label = { Text(item.nameFa, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Nava.PrimaryContainer,
                        selectedLabelColor = Nava.OnPrimaryContainer,
                        labelColor = Nava.OnSurface
                    )
                )
            }
        }
        OutlinedTextField(
            value = photoLabel,
            onValueChange = { photoLabel = it },
            label = { Text("جای عکس: توضیح عکس کسب‌وکار") },
            singleLine = true,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = offer,
            onValueChange = { offer = it },
            label = { Text("پیشنهاد یا آفر") },
            singleLine = true,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = discount,
            onValueChange = { discount = it.filter { ch -> ch.isDigit() }.take(2) },
            label = { Text("درصد تخفیف نمایشی") },
            singleLine = true,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = isVip,
                onClick = { isVip = !isVip },
                label = { Text("VIP") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Nava.PrimaryContainer,
                    selectedLabelColor = Nava.OnPrimaryContainer,
                    labelColor = Nava.OnSurface
                )
            )
            FilterChip(
                selected = approved,
                onClick = { approved = !approved },
                label = { Text("تأیید و انتشار در جست‌وجو") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Nava.PrimaryContainer,
                    selectedLabelColor = Nava.OnPrimaryContainer,
                    labelColor = Nava.OnSurface
                )
            )
        }
        error?.let { Text(it, fontSize = 12.sp, color = Nava.Primary) }
        Button(
            onClick = {
                if (name.isBlank()) {
                    error = "نام کسب‌وکار را بنویس."
                } else {
                    error = null
                    onAdd(
                        AdminBusinessEntry(
                            id = "admin-" + System.currentTimeMillis(),
                            nameFa = name.trim(),
                            category = category,
                            neighborhoodId = neighborhood.id,
                            offerTitleFa = offer.trim(),
                            discountPercent = discount.toIntOrNull() ?: 0,
                            isVip = isVip,
                            photoLabelFa = photoLabel.trim(),
                            approved = approved
                        )
                    )
                    name = ""
                    offer = ""
                    discount = ""
                    photoLabel = ""
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Nava.PrimaryContainer)
        ) {
            Text("ثبت کسب‌وکار", color = Nava.OnPrimaryContainer)
        }

        Text(
            "کسب‌وکارهای ثبت‌شده ادمین",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Nava.Primary
        )
        entries.forEach { entry ->
            val quarantine = AdminBusinessOps.quarantineReasonFa(entry)
            val place = HamedanDemoData.neighborhoodById(entry.neighborhoodId)?.nameFa ?: "محله نامعتبر"
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(entry.nameFa, fontSize = 13.sp, color = Nava.OnSurface)
                    Text(
                        quarantine ?: ("${entry.category.titleFa} — $place — " +
                            if (entry.approved) "تأییدشده و در جست‌وجو" else "در انتظار تأیید"),
                        fontSize = 11.sp,
                        color = if (quarantine != null) AuroraPalette.Rose else Nava.OnSurfaceVariant
                    )
                }
                if (quarantine == null) {
                    TextButton(onClick = { onSetApproved(entry.id, !entry.approved) }) {
                        Text(
                            if (entry.approved) "پنهان کن" else "تأیید کن",
                            color = Nava.Primary
                        )
                    }
                }
            }
        }

        val boualiCount = OsmHamedanBusinesses.seeds.count { it.neighborhoodId == "bouali" }
        val mahdiehCount = OsmHamedanBusinesses.seeds.count { it.neighborhoodId == "mahdieh" }
        val unverifiedCount = OsmHamedanBusinesses.seeds.count {
            it.id !in osmApprovedIds && it.id !in osmHiddenIds
        }
        Text(
            "بررسی کسب‌وکارهای OpenStreetMap",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Nava.Primary
        )
        Text(
            "بوعلی: ${LocalBusinessSearchOps.toPersianDigits(boualiCount.toString())} مورد • " +
                "مهدیه: ${LocalBusinessSearchOps.toPersianDigits(mahdiehCount.toString())} مورد • " +
                "تأییدنشده: ${LocalBusinessSearchOps.toPersianDigits(unverifiedCount.toString())} مورد. " +
                "${OsmHamedanBusinesses.SOURCE_LABEL_FA}، ${OsmHamedanBusinesses.EXTRACTED_FA}. " +
                "تأیید یا پنهان‌کردن فقط روی همین گوشی ذخیره می‌شود.",
            fontSize = 11.sp,
            color = Nava.OnSurfaceVariant
        )
        OutlinedTextField(
            value = osmReviewQuery,
            onValueChange = { osmReviewQuery = it },
            label = { Text("جست‌وجو در فهرست بررسی ادمین") },
            singleLine = true,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        val reviewMatches = OsmHamedanBusinesses.seeds.filter { seed ->
            val q = LocalBusinessSearchOps.normalize(osmReviewQuery)
            q.isBlank() || q in LocalBusinessSearchOps.normalize(
                "${seed.nameFa} ${seed.streetFa} ${seed.category.titleFa}"
            )
        }
        Text(
            "نمایش ${LocalBusinessSearchOps.toPersianDigits(reviewMatches.take(40).size.toString())} مورد از " +
                LocalBusinessSearchOps.toPersianDigits(reviewMatches.size.toString()) +
                " مورد؛ برای بقیه نام کسب‌وکار را جست‌وجو کنید.",
            fontSize = 11.sp,
            color = Nava.OnSurfaceVariant
        )
        reviewMatches.take(40).forEach { seed ->
            val approved = seed.id in osmApprovedIds
            val hidden = seed.id in osmHiddenIds
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(seed.nameFa, fontSize = 13.sp, color = Nava.OnSurface)
                Text(
                    "${seed.category.titleFa} — ${seed.streetFa} — " +
                        when {
                            hidden -> "پنهان از جست‌وجو"
                            approved -> "تأییدشده توسط ادمین"
                            else -> "تأییدنشده"
                        },
                    fontSize = 11.sp,
                    color = Nava.OnSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { onOsmSetApproved(seed.id, !approved) }) {
                        Text(if (approved) "برداشتن تأیید" else "تأیید کن", color = Nava.Primary)
                    }
                    TextButton(onClick = { onOsmSetHidden(seed.id, !hidden) }) {
                        Text(if (hidden) "نمایش بده" else "پنهان کن", color = Nava.Primary)
                    }
                }
            }
        }
    }
}

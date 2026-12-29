package ir.baios.toolbox.search

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.MainActivity
import ir.baios.toolbox.baiospage.baiosActionClass
import ir.baios.toolbox.baiospage.baiosCatalog
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.nava.navaInset
import ir.baios.toolbox.reminders.RoomReminderOps
import ir.baios.toolbox.reminders.RoomReminderStore
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.LocalRoomStateStore
import ir.baios.toolbox.rooms.RoomDataStore
import ir.baios.toolbox.secondmemory.SecondMemoryActivity
import ir.baios.toolbox.secondmemory.SecondMemoryStore
import ir.baios.toolbox.ui.toolboxCatalogDescriptors

/**
 * جستجوی سراسری برنامه (کاملاً محلی روی گوشی):
 * ابزارها، بخش‌های صفحه بایوس، یادداشت‌ها و یادآوری‌های اتاق فعال را جستجو می‌کند.
 * داده شخصی و کسب‌وکار کاملاً جدا می‌مانند و نتیجه هر اتاق فقط از همان اتاق می‌آید.
 */
class GlobalSearchActivity : ComponentActivity() {
    companion object {
        const val EXTRA_ROOM_ID = "extra_room_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val roomState = LocalRoomStateStore.load(this)
        val requestedRoom = intent?.getStringExtra(EXTRA_ROOM_ID)?.let { AppRoom.fromId(it) }
        val initialRoom = GlobalSearchEngine.resolveVisibleRoom(roomState, requestedRoom)

        val tools = toolboxCatalogDescriptors()
        val baiosCategories = baiosCatalog()
        val roomDataStore = RoomDataStore.fromContext(this)
        val memoryStore = SecondMemoryStore.fromContext(this)
        val reminderStore = RoomReminderStore.fromContext(this)

        setContent {
            GlassScreen {
                GlobalSearchScreen(
                    initialRoom = initialRoom,
                    businessActivated = roomState.businessActivated,
                    tools = tools,
                    baiosCategories = baiosCategories,
                    loadRoomEntries = { room -> roomDataStore.entries(room) },
                    loadMemoryNotes = { room -> memoryStore.notes(room) },
                    loadReminders = { room -> reminderStore.reminders(room) },
                    onOpenResult = { result, activeRoom -> openResult(result, activeRoom) },
                    onBack = { finish() }
                )
            }
        }
    }

    private fun openResult(result: SearchResult, activeRoom: AppRoom) {
        when (result.source) {
            "tool" -> {
                val intent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(MainActivity.EXTRA_OPEN_TOOLS, true)
                    result.targetId?.let { putExtra(MainActivity.EXTRA_INITIAL_TOOL_ID, it) }
                }
                startActivity(intent)
                finish()
            }
            "baios" -> {
                val action = result.targetId ?: return
                val cls = baiosActionClass(action) ?: return
                if (cls == GlobalSearchActivity::class.java) return
                val intent = Intent(this, cls)
                when (action) {
                    "second_memory" -> intent.putExtra(SecondMemoryActivity.EXTRA_ROOM_ID, activeRoom.id)
                }
                startActivity(intent)
            }
            "room_note" -> {
                val intent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                startActivity(intent)
                finish()
            }
            "second_memory" -> {
                startActivity(
                    Intent(this, SecondMemoryActivity::class.java)
                        .putExtra(SecondMemoryActivity.EXTRA_ROOM_ID, activeRoom.id)
                )
            }
            "reminder" -> {
                startActivity(
                    Intent(this, ir.baios.toolbox.reminders.RoomRemindersActivity::class.java)
                        .putExtra(ir.baios.toolbox.reminders.RoomRemindersActivity.EXTRA_ROOM_ID, activeRoom.id)
                )
            }
        }
    }
}

@Composable
private fun GlobalSearchScreen(
    initialRoom: AppRoom,
    businessActivated: Boolean,
    tools: List<ir.baios.toolbox.catalog.CatalogDescriptor>,
    baiosCategories: List<ir.baios.toolbox.baiospage.BaiosCategory>,
    loadRoomEntries: (AppRoom) -> List<ir.baios.toolbox.rooms.RoomEntry>,
    loadMemoryNotes: (AppRoom) -> List<ir.baios.toolbox.secondmemory.SecondMemoryNote>,
    loadReminders: (AppRoom) -> List<ir.baios.toolbox.reminders.RoomReminder>,
    onOpenResult: (SearchResult, AppRoom) -> Unit,
    onBack: () -> Unit
) {
    var activeRoom by rememberSaveable { mutableStateOf(initialRoom) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(SearchFilter.ALL) }

    val roomEntries = remember(activeRoom) { loadRoomEntries(activeRoom) }
    val memoryNotes = remember(activeRoom) { loadMemoryNotes(activeRoom) }
    val reminders = remember(activeRoom) { loadReminders(activeRoom) }

    val snapshot = remember(query, activeRoom, selectedFilter, roomEntries, memoryNotes, reminders) {
        GlobalSearchEngine.search(
            query = query,
            room = activeRoom,
            filter = selectedFilter,
            tools = tools,
            baiosCategories = baiosCategories,
            roomEntries = roomEntries,
            secondMemoryNotes = memoryNotes,
            reminders = reminders
        )
    }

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
                        "جستجوی سراسری برنامه",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.OnSurface
                    )
                    Text(
                        "محلی روی گوشی • اتاق «${activeRoom.titleFa}»",
                        fontSize = 12.sp,
                        color = Nava.OnSurfaceVariant
                    )
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
            }

            if (businessActivated) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .navaGlass(18)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppRoom.entries.forEach { room ->
                        val selected = activeRoom == room
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) Nava.PrimaryContainer
                                    else Color.Transparent
                                )
                                .clickable { activeRoom = room }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                room.titleFa,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) Nava.OnPrimaryContainer else Nava.OnSurface
                            )
                        }
                    }
                }
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .navaGlass(22)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .navaInset(16)
                        .padding(horizontal = 8.dp)
                ) {
                    TextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                "ابزار، بخش بایوس، یادداشت یا یادآوری را جستجو کن...",
                                fontSize = 13.sp,
                                color = Nava.OnSurfaceVariant
                            )
                        },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                TextButton(onClick = { query = "" }) {
                                    Text("پاک", color = Nava.Primary, fontSize = 12.sp)
                                }
                            }
                        } else null,
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = Nava.OnSurface,
                            unfocusedTextColor = Nava.OnSurface,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            cursorColor = Nava.PrimaryContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("global-search-input")
                    )
                }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SearchFilter.entries.forEach { filter ->
                        val active = selectedFilter == filter
                        val countFa = RoomReminderOps.toPersianDigits(snapshot.countFor(filter).toString())
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (active) Nava.PrimaryContainer else Nava.SurfaceContainer.copy(alpha = 0.65f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { selectedFilter = filter }
                        ) {
                            Text(
                                "${filter.labelFa} ($countFa)",
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) Nava.OnPrimaryContainer else Nava.OnSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Text(
                    "داده شخصی و کسب‌وکار کاملاً جدا هستند و نتیجه هر اتاق فقط از همان اتاق می‌آید. هیچ پیام، تماس، پرداخت، اتصال به مغازه یا ارسال به سرور وجود ندارد.",
                    fontSize = 11.sp,
                    color = Nava.OnSurfaceVariant,
                    lineHeight = 18.sp
                )
            }

            if (snapshot.filtered.isEmpty()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .navaGlass(20)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "نتیجه‌ای پیدا نشد",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.OnSurface
                    )
                    Text(
                        "در اتاق «${activeRoom.titleFa}» موردی مطابق عبارت «${query.trim()}» پیدا نشد.",
                        fontSize = 12.sp,
                        color = Nava.OnSurfaceVariant
                    )
                }
            } else {
                val resultsCountFa = RoomReminderOps.toPersianDigits(snapshot.filtered.size.toString())
                Text(
                    "$resultsCountFa نتیجه در «${activeRoom.titleFa}»",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Nava.Primary
                )
                Column(
                    Modifier
                        .fillMaxWidth()
                        .navaGlass(24)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    snapshot.filtered.forEach { item ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
                                .clickable(enabled = item.source != "baios" || item.targetId != null) {
                                    onOpenResult(item, activeRoom)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    item.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Nava.OnSurface
                                )
                                Text(
                                    item.subtitle,
                                    fontSize = 12.sp,
                                    color = Nava.OnSurfaceVariant,
                                    lineHeight = 18.sp
                                )
                            }
                            Text(
                                item.kind.labelFa,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = when (item.kind) {
                                    SearchResultKind.TOOL -> Nava.PrimaryContainer
                                    SearchResultKind.BAIOS_SECTION -> Nava.Primary
                                    SearchResultKind.NOTE -> Nava.Secondary
                                    SearchResultKind.REMINDER -> Nava.PrimaryContainer
                                },
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

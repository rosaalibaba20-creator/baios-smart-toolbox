package ir.baios.toolbox.favorites

import android.content.Intent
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
import ir.baios.toolbox.baiospage.BaiosItem
import ir.baios.toolbox.baiospage.BaiosStatus
import ir.baios.toolbox.baiospage.baiosActionClass
import ir.baios.toolbox.baiospage.baiosCatalog
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.secondmemory.SecondMemoryActivity

/** علاقه‌مندی‌ها و دسترسی سریع؛ سنجاق‌ها ماندگار و فقط روی همین گوشی‌اند. */
class FavoritesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                FavoritesScreen(
                    onBack = { finish() },
                    onOpen = { item ->
                        val cls = item.action?.let { baiosActionClass(it) }
                        if (cls != null) {
                            val intent = Intent(this, cls)
                            if (item.action == "second_memory") {
                                intent.putExtra(SecondMemoryActivity.EXTRA_ROOM_ID, AppRoom.LIFE.id)
                            }
                            startActivity(intent)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun FavoritesScreen(onBack: () -> Unit, onOpen: (BaiosItem) -> Unit) {
    val context = LocalContext.current
    val items = remember {
        baiosCatalog().flatMap { it.items }
            .filter { it.status == BaiosStatus.BUILT && it.action != null && it.id != "favorites" }
            .distinctBy { it.id }
    }
    val validIds = remember(items) { items.map { it.id }.toSet() }
    var pinned by remember { mutableStateOf(FavoritesModel.load(context, validIds)) }
    var feedback by remember { mutableStateOf<String?>(null) }
    fun toggle(item: BaiosItem) {
        val next = FavoritesModel.toggle(pinned, item.id, validIds)
        if (next == pinned && item.id !in pinned) {
            feedback = "حداکثر ${FavoritesModel.MAX_PINNED} بخش سنجاق می‌شود؛ اول یکی را بردار."
            return
        }
        pinned = next
        FavoritesModel.save(context, next)
        feedback = if (item.id in next) "«${item.title}» سنجاق شد." else "سنجاق «${item.title}» برداشته شد."
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("علاقه‌مندی‌ها و دسترسی سریع", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                    Text("بخش‌های پرکاربرد را سنجاق کن؛ انتخاب‌ها فقط روی همین گوشی می‌مانند.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
            }
            Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("سنجاق‌شده‌ها (${pinned.size} از ${FavoritesModel.MAX_PINNED})",
                    fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                if (pinned.isEmpty()) {
                    Text("هنوز چیزی سنجاق نشده است؛ از فهرست زیر بخش دلخواهت را انتخاب کن.",
                        fontSize = 14.sp, color = Nava.OnSurfaceVariant)
                } else {
                    pinned.mapNotNull { id -> items.firstOrNull { it.id == id } }.forEach { item ->
                        FavoriteRow(item, pinned = true, onOpen = { onOpen(item) }, onToggle = { toggle(item) })
                    }
                }
            }
            Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("همه بخش‌ها", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                items.forEach { item ->
                    FavoriteRow(item, pinned = item.id in pinned, onOpen = { onOpen(item) }, onToggle = { toggle(item) })
                }
            }
            feedback?.let { Text(it, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Nava.PrimaryContainer) }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FavoriteRow(item: BaiosItem, pinned: Boolean, onOpen: () -> Unit, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
            .clickable { onOpen() }.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(item.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
            Text(if (pinned) "سنجاق‌شده؛ برای بازکردن لمس کن" else "برای بازکردن لمس کن",
                fontSize = 12.sp, color = Nava.OnSurfaceVariant)
        }
        TextButton(onClick = onToggle) {
            Text(if (pinned) "برداشتن سنجاق" else "سنجاق کن", color = Nava.Primary)
        }
    }
}

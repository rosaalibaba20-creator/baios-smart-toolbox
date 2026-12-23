package ir.baios.toolbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.baios.toolbox.api.ToolEntry
import ir.baios.toolbox.converter.LengthTool

private val tools: List<ToolEntry> = listOf(LengthTool)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFFE4BA65),
                background = Color(0xFF101827),
                surface = Color(0xFF1B2639)
            )) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(modifier = Modifier.fillMaxSize()) { ToolboxHome() }
                }
            }
        }
    }
}

@Composable
private fun ToolboxHome() {
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val active = tools.firstOrNull { it.id == selectedId }
    BackHandler(enabled = active != null) { selectedId = null }
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(active?.title ?: "جعبه‌ابزار بایوس", style = MaterialTheme.typography.headlineMedium)
        if (active != null) {
            Button(onClick = { selectedId = null }) { Text("بازگشت به خانه") }
            active.Content()
        } else {
            Text("ابزارهای من", style = MaterialTheme.typography.titleMedium)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(tools, key = { it.id }) { tool ->
                    Card(onClick = { selectedId = tool.id }, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(tool.title, style = MaterialTheme.typography.titleLarge)
                            Text(tool.description, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

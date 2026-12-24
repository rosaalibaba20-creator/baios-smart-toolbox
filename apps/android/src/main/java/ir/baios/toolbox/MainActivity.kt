package ir.baios.toolbox

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.deals.GroupBuyActivity
import ir.baios.toolbox.deals.NeedsActivity
import ir.baios.toolbox.local.NeighborhoodActivity
import ir.baios.toolbox.local.WalletActivity
import ir.baios.toolbox.modules.ModulesActivity
import ir.baios.toolbox.reviews.ShopReviewsActivity
import ir.baios.toolbox.today.PlanMyDayActivity
import ir.baios.toolbox.ui.ToolboxRoute
import ir.baios.toolbox.voice.VoiceActivity

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            // The shortcut panel sits in the layout flow below the toolbox,
            // never as an overlay. It stays compact (three short rows) so
            // the catalog keeps most of the screen: a tall stacked panel
            // squeezed the catalog until its search field was not even
            // composed on a short viewport, which the device tests caught.
            Column(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    ToolboxRoute()
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0B3D2E))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ShortcutButton("امتیاز و نظر مغازه", Modifier.weight(1f)) {
                            startActivity(Intent(this@MainActivity, ShopReviewsActivity::class.java))
                        }
                        ShortcutButton("کیف عضویت", Modifier.weight(1f)) {
                            startActivity(Intent(this@MainActivity, WalletActivity::class.java))
                        }
                        ShortcutButton("محله من", Modifier.weight(1f)) {
                            startActivity(Intent(this@MainActivity, NeighborhoodActivity::class.java))
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ShortcutButton("اعلام نیاز", Modifier.weight(1f)) {
                            startActivity(Intent(this@MainActivity, NeedsActivity::class.java))
                        }
                        ShortcutButton("خرید گروهی", Modifier.weight(1f)) {
                            startActivity(Intent(this@MainActivity, GroupBuyActivity::class.java))
                        }
                        ShortcutButton("امروزم را بچین", Modifier.weight(1f)) {
                            startActivity(Intent(this@MainActivity, PlanMyDayActivity::class.java))
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ShortcutButton("🧩 انتخاب بخش‌ها", Modifier.weight(1f), height = 48) {
                            startActivity(Intent(this@MainActivity, ModulesActivity::class.java))
                        }
                        Button(
                            onClick = {
                                startActivity(Intent(this@MainActivity, VoiceActivity::class.java))
                            },
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFC9A227)
                            )
                        ) {
                            Text(
                                "🎙 فرمان صوتی",
                                fontSize = 15.sp,
                                color = Color(0xFF0B3D2E),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutButton(
    label: String,
    modifier: Modifier = Modifier,
    height: Int = 44,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(height.dp),
        shape = RoundedCornerShape(22.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF114C3A))
    ) {
        Text(
            label,
            fontSize = 12.sp,
            color = Color(0xFFC9A227),
            textAlign = TextAlign.Center
        )
    }
}

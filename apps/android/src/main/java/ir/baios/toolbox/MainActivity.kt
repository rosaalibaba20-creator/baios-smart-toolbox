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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
            // The gold voice bar sits in the layout flow below the toolbox,
            // never as an overlay: an overlay covered the bottom navigation
            // and the header, so taps (and the device tests) hit the mic
            // instead of the toolbox controls underneath it.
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
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Button(
                        onClick = {
                            startActivity(
                                Intent(this@MainActivity, ShopReviewsActivity::class.java)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF114C3A)
                        )
                    ) {
                        Text(
                            "امتیاز و نظرهای مغازه",
                            fontSize = 14.sp,
                            color = Color(0xFFC9A227)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                startActivity(
                                    Intent(this@MainActivity, WalletActivity::class.java)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(23.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF114C3A)
                            )
                        ) {
                            Text(
                                "کیف عضویت",
                                fontSize = 14.sp,
                                color = Color(0xFFC9A227)
                            )
                        }
                        Button(
                            onClick = {
                                startActivity(
                                    Intent(this@MainActivity, NeighborhoodActivity::class.java)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(23.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF114C3A)
                            )
                        ) {
                            Text(
                                "محله من",
                                fontSize = 14.sp,
                                color = Color(0xFFC9A227)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                startActivity(
                                    Intent(this@MainActivity, NeedsActivity::class.java)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(23.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF114C3A)
                            )
                        ) {
                            Text(
                                "اعلام نیاز",
                                fontSize = 14.sp,
                                color = Color(0xFFC9A227)
                            )
                        }
                        Button(
                            onClick = {
                                startActivity(
                                    Intent(this@MainActivity, GroupBuyActivity::class.java)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(23.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF114C3A)
                            )
                        ) {
                            Text(
                                "خرید گروهی",
                                fontSize = 14.sp,
                                color = Color(0xFFC9A227)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            startActivity(
                                Intent(this@MainActivity, PlanMyDayActivity::class.java)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(23.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF114C3A)
                        )
                    ) {
                        Text(
                            "امروزم را بچین",
                            fontSize = 15.sp,
                            color = Color(0xFFC9A227)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            startActivity(
                                Intent(this@MainActivity, ModulesActivity::class.java)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF114C3A)
                        )
                    ) {
                        Text(
                            "🧩 انتخاب بخش‌ها — دفتر اعتماد",
                            fontSize = 16.sp,
                            color = Color(0xFFC9A227)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            startActivity(
                                Intent(this@MainActivity, VoiceActivity::class.java)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFC9A227)
                        )
                    ) {
                        Text(
                            "🎙 فرمان صوتی — بگو چراغ‌قوه‌ام را روشن کن",
                            fontSize = 16.sp,
                            color = Color(0xFF0B3D2E)
                        )
                    }
                }
            }
        }
    }
}

package ir.baios.toolbox.about

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.R
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass

/**
 * درباره برنامه و نسخه (کاملاً محلی روی گوشی):
 * نمایش نام برنامه، نسخه نصب‌شده، توضیح کوتاه فارسی و مرزهای روشن بخش‌های محلی و نمایشی.
 * هیچ پیام، تماس، پرداخت، اتصال به مغازه یا ارسال به سرور وجود ندارد.
 */
class AboutAppActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val versionName = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName
        }.getOrNull()
        val info = AboutAppCatalog.build(
            appName = getString(R.string.app_name),
            versionName = versionName
        )
        setContent {
            GlassScreen {
                AboutAppScreen(info = info, onBack = { finish() })
            }
        }
    }
}

@Composable
private fun AboutAppScreen(info: AboutAppInfo, onBack: () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "درباره برنامه و نسخه",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.OnSurface
                    )
                    Text(
                        "اطلاعات محلی و شفافیت عملکرد",
                        fontSize = 12.sp,
                        color = Nava.OnSurfaceVariant
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = Nava.Primary)
                }
            }

            // App name, version, and summary card
            Column(
                Modifier
                    .fillMaxWidth()
                    .navaGlass(26)
                    .padding(18.dp)
                    .testTag("about-version-card"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    info.appNameFa,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Nava.OnSurface
                )
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Nava.PrimaryContainer.copy(alpha = 0.2f)
                ) {
                    Text(
                        info.versionLabelFa,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.PrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
                Text(
                    info.summaryFa,
                    fontSize = 14.sp,
                    color = Nava.OnSurfaceVariant,
                    lineHeight = 23.sp
                )
            }

            // Honest local & demo boundaries card
            Column(
                Modifier
                    .fillMaxWidth()
                    .navaGlass(24)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "مرزهای محلی و نمایشی بخش‌ها",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Nava.Primary
                )
                info.boundaries.forEach { item ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                item.titleFa,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Nava.OnSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                item.badgeFa,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = when (item.badgeFa) {
                                    "محلی" -> Nava.PrimaryContainer
                                    "نمایشی" -> Nava.Primary
                                    "بدون ارسال" -> Nava.Secondary
                                    else -> Nava.OnSurfaceVariant
                                }
                            )
                        }
                        Text(
                            item.detailFa,
                            fontSize = 12.sp,
                            color = Nava.OnSurfaceVariant,
                            lineHeight = 19.sp
                        )
                    }
                }
            }

            Text(
                info.footerFa,
                fontSize = 12.sp,
                color = Nava.OnSurfaceVariant,
                lineHeight = 19.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            OutlinedButton(
                onClick = onBack,
                border = BorderStroke(1.dp, Nava.GlassBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("بازگشت", color = Nava.OnSurface, fontSize = 14.sp)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

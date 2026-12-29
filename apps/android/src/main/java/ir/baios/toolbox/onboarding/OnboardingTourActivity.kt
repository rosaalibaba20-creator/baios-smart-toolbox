package ir.baios.toolbox.onboarding

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass

/**
 * آموزش شروع کار (کاملاً محلی روی گوشی):
 * آشنایی کوتاه با خانه، دستیار، برنامه، جعبه ابزار و صفحه بایوس
 * با امکان رد کردن یا مشاهده دوباره در هر زمان.
 */
class OnboardingTourActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                var state by remember { mutableStateOf(OnboardingStore.load(this)) }
                OnboardingTourScreen(
                    state = state,
                    onUpdate = { next ->
                        state = next
                        OnboardingStore.save(this, next)
                    },
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun OnboardingTourScreen(
    state: OnboardingState,
    onUpdate: (OnboardingState) -> Unit,
    onBack: () -> Unit
) {
    val currentIndex = state.lastStepIndex.coerceIn(0, OnboardingOps.lastIndex)
    val step = OnboardingOps.stepAt(currentIndex)
    val isFirst = currentIndex == 0
    val isLast = currentIndex == OnboardingOps.lastIndex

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
                        "آموزش شروع کار",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.OnSurface
                    )
                    Text(
                        "آشنایی کوتاه با ۵ بخش اصلی برنامه • ${state.status.labelFa}",
                        fontSize = 12.sp,
                        color = Nava.OnSurfaceVariant
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = Nava.Primary)
                }
            }

            // Step selector pills
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OnboardingOps.steps.forEachIndexed { idx, s ->
                    val active = idx == currentIndex
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                if (active) Nava.PrimaryContainer
                                else Nava.SurfaceContainer.copy(alpha = 0.6f)
                            )
                            .clickable { onUpdate(OnboardingOps.goTo(state, idx)) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            s.emoji,
                            fontSize = 16.sp
                        )
                    }
                }
            }

            // Main step card
            Column(
                Modifier
                    .fillMaxWidth()
                    .navaGlass(26)
                    .padding(20.dp)
                    .testTag("onboarding-step-${step.id}"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = Nava.PrimaryContainer.copy(alpha = 0.2f)
                    ) {
                        Text(
                            "گام ${step.stepNumberFa}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Nava.PrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    Text(step.emoji, fontSize = 32.sp)
                }

                Text(
                    step.titleFa,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Nava.OnSurface
                )
                Text(
                    step.summaryFa,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Nava.Primary,
                    lineHeight = 24.sp
                )
                Text(
                    step.detailFa,
                    fontSize = 14.sp,
                    color = Nava.OnSurfaceVariant,
                    lineHeight = 23.sp
                )
            }

            // Controls: Previous / Next (or Finish)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onUpdate(OnboardingOps.previous(state)) },
                    enabled = !isFirst,
                    border = BorderStroke(1.dp, Nava.GlassBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("گام قبلی", color = Nava.OnSurface)
                }
                Button(
                    onClick = {
                        if (isLast) {
                            onUpdate(OnboardingOps.complete(state))
                        } else {
                            onUpdate(OnboardingOps.next(state))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Nava.PrimaryContainer),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(
                        if (isLast) "پایان آموزش" else "گام بعدی",
                        color = Nava.OnPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Skip or replay
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.status != OnboardingStatus.COMPLETED) {
                    TextButton(
                        onClick = {
                            onUpdate(OnboardingOps.skip(state))
                            onBack()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("رد کردن آموزش", color = Nava.OnSurfaceVariant)
                    }
                }
                TextButton(
                    onClick = { onUpdate(OnboardingOps.restart()) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("مشاهده دوباره از ابتدا", color = Nava.Primary)
                }
            }

            if (state.status == OnboardingStatus.COMPLETED) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Nava.PrimaryContainer.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "آموزش شروع کار تکمیل شد. هر زمان خواستی می‌توانی از خانه، تنظیمات یا فرمان صوتی «بایوس آموزش شروع کار» دوباره ببینیش.",
                        fontSize = 13.sp,
                        color = Nava.OnSurface,
                        lineHeight = 20.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Text(
                "این آموزش فقط روی همین گوشی ذخیره می‌شود؛ هیچ پیام، تماس، پرداخت، اتصال به مغازه یا ارسال به سرور وجود ندارد و هیچ قابلیتی حذف نمی‌شود.",
                fontSize = 11.sp,
                color = Nava.OnSurfaceVariant,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

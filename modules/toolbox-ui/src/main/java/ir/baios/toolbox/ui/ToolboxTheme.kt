package ir.baios.toolbox.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.sp

/**
 * «نوا» glass + soft-neumorphism shell for the toolbox (rosa's prompt,
 * batch three 2026-12-26): smoky-plum translucent panels over a warm
 * dusk bokeh backdrop, bright glass rim, recessed search well, raised
 * cards, and phosphor lime reserved for active states and primary
 * actions. This module cannot import the app shell, so the same palette
 * values are kept here; destinations and stored data are unchanged.
 */
internal val Ink = Color(0xFF1A1015)
internal val Panel = Color(0xFF271D21)
internal val PanelRaised = Color(0xFF32272C)
internal val PanelLowest = Color(0xFF150B10)
internal val Violet = Color(0xFFB8E933)
internal val Gold = Color(0xFFE5FFA4)
internal val Lime = Color(0xFFB8E933)
internal val OnLime = Color(0xFF4D6600)
internal val Pearl = Color(0xFFF1DDE4)
internal val Muted = Color(0xFFC4C9AF)
internal val Mint = Color(0xFFF2B9B1)
internal val GlassBorder = Pearl.copy(alpha = 0.15f)

private val toolboxColors = darkColorScheme(
    primary = Lime,
    onPrimary = OnLime,
    primaryContainer = Lime,
    onPrimaryContainer = OnLime,
    secondary = Mint,
    onSecondary = Color(0xFF4A2622),
    secondaryContainer = PanelRaised,
    onSecondaryContainer = Pearl,
    tertiary = Gold,
    onTertiary = OnLime,
    background = Ink,
    onBackground = Pearl,
    surface = Panel.copy(alpha = 0.82f),
    onSurface = Pearl,
    surfaceVariant = PanelRaised.copy(alpha = 0.82f),
    onSurfaceVariant = Muted,
    outline = Pearl.copy(alpha = 0.35f),
    outlineVariant = GlassBorder,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

private val toolboxTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 29.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 25.sp, lineHeight = 36.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 29.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 25.sp),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 22.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 22.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 20.sp)
)

private val toolboxShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ToolboxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = toolboxColors,
        typography = toolboxTypography,
        shapes = toolboxShapes,
        content = content
    )
}

/** Warm dusk bokeh backdrop behind the toolbox glass, drawn on the phone. */
@Composable
internal fun ToolboxBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF33202A), Ink, PanelLowest)
                )
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFF2B9B1).copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(w * 0.82f, h * 0.10f),
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.82f, h * 0.10f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFE06A2C).copy(alpha = 0.26f), Color.Transparent),
                    center = Offset(w * 0.12f, h * 0.34f),
                    radius = w * 0.60f
                ),
                radius = w * 0.60f,
                center = Offset(w * 0.12f, h * 0.34f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Lime.copy(alpha = 0.13f), Color.Transparent),
                    center = Offset(w * 0.72f, h * 0.78f),
                    radius = w * 0.52f
                ),
                radius = w * 0.52f,
                center = Offset(w * 0.72f, h * 0.78f)
            )
            val lights = listOf(
                Triple(0.16f, 0.07f, 0.030f), Triple(0.34f, 0.05f, 0.020f),
                Triple(0.55f, 0.09f, 0.026f), Triple(0.88f, 0.20f, 0.034f),
                Triple(0.08f, 0.22f, 0.022f), Triple(0.66f, 0.30f, 0.018f),
                Triple(0.24f, 0.52f, 0.024f), Triple(0.92f, 0.58f, 0.020f),
                Triple(0.44f, 0.68f, 0.028f), Triple(0.14f, 0.86f, 0.022f),
                Triple(0.80f, 0.92f, 0.030f)
            )
            lights.forEachIndexed { index, (x, y, r) ->
                drawCircle(
                    color = Color.White.copy(alpha = if (index % 2 == 0) 0.10f else 0.06f),
                    radius = w * r,
                    center = Offset(w * x, h * y)
                )
            }
            drawRect(Ink.copy(alpha = 0.38f))
        }
    }
}

package ir.baios.toolbox.ui

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
internal val Ink = AuroraPalette.Ink
internal val Panel = AuroraPalette.Panel
internal val PanelRaised = AuroraPalette.Raised
internal val PanelLowest = AuroraPalette.Lowest
internal val Violet = AuroraPalette.Lime
internal val Gold = AuroraPalette.Gold
internal val Lime = AuroraPalette.Lime
internal val OnLime = AuroraPalette.OnLime
internal val Pearl = AuroraPalette.Text
internal val Muted = AuroraPalette.Muted
internal val Mint = AuroraPalette.Rose
internal val GlassBorder = AuroraPalette.Rim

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
    surface = AuroraPalette.ReadingPanel,
    onSurface = Pearl,
    surfaceVariant = AuroraPalette.ReadingRaised,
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
fun AuroraMaterialTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = toolboxColors,
        typography = toolboxTypography,
        shapes = toolboxShapes,
        content = content
    )
}

@Composable
fun ToolboxTheme(content: @Composable () -> Unit) = AuroraMaterialTheme(content)

/** All catalog and tool detail pages use the same Aurora atmosphere. */
@Composable
internal fun ToolboxBackdrop(modifier: Modifier = Modifier) {
    AuroraAtmosphere(modifier)
}

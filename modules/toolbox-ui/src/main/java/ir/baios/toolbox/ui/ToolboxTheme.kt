package ir.baios.toolbox.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

internal val Ink = Color(0xFF171126)
internal val Panel = Color(0xFF261D39)
internal val PanelRaised = Color(0xFF342648)
internal val Violet = Color(0xFF8966CC)
internal val Gold = Color(0xFFF1CE74)
internal val Pearl = Color(0xFFF8F3F9)
internal val Muted = Color(0xFFC9BBD7)
internal val Mint = Color(0xFF8DE0CD)

private val toolboxColors = darkColorScheme(
    primary = Gold,
    onPrimary = Color(0xFF302009),
    primaryContainer = Color(0xFF5A4323),
    onPrimaryContainer = Color(0xFFFFE6A9),
    secondary = Violet,
    onSecondary = Ink,
    secondaryContainer = Color(0xFF483566),
    onSecondaryContainer = Pearl,
    tertiary = Mint,
    onTertiary = Color(0xFF103D36),
    background = Ink,
    onBackground = Pearl,
    surface = Panel,
    onSurface = Pearl,
    surfaceVariant = PanelRaised,
    onSurfaceVariant = Muted,
    outline = Color(0xFF79678E),
    outlineVariant = Color(0xFF46385C),
    error = Color(0xFFFFB4BB)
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

@Composable
fun ToolboxTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = toolboxColors, typography = toolboxTypography, content = content)
}

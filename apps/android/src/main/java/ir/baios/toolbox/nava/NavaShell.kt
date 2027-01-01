package ir.baios.toolbox.nava

import ir.baios.toolbox.ui.AuroraPalette
import ir.baios.toolbox.ui.auroraGlass
import ir.baios.toolbox.ui.AuroraArt
import ir.baios.toolbox.ui.AuroraIllustration
import ir.baios.toolbox.ui.AuroraAtmosphere
import ir.baios.toolbox.ui.AuroraMaterialTheme

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * «نوا» glass + neumorphic shell given by rosa (2026-12-25), mounted on the
 * existing logic of the home and voice screens. Colours and shadows come
 * from her design file; the warm aurora backdrop is drawn on the phone
 * (no external image is loaded) and the glass is the light native version:
 * translucent indigo surfaces, bright rim and soft shadow, without a real
 * backdrop blur library.
 */
object Nava {
    val Background = AuroraPalette.Ink
    val SurfaceLowest = AuroraPalette.Lowest
    val SurfaceLow = AuroraPalette.Panel
    val SurfaceContainer = AuroraPalette.Panel
    val SurfaceHigh = AuroraPalette.Raised
    val SurfaceHighest = AuroraPalette.Raised
    val OnSurface = AuroraPalette.Text
    val OnSurfaceVariant = AuroraPalette.Muted
    val Primary = AuroraPalette.Gold
    val PrimaryContainer = AuroraPalette.Lime
    val OnPrimaryContainer = AuroraPalette.OnLime
    val Secondary = AuroraPalette.Rose
    val OutlineVariant = AuroraPalette.Rim
    val GlassBorder = AuroraPalette.Rim
}

@Composable
fun NavaBackdrop(modifier: Modifier = Modifier) = AuroraAtmosphere(modifier)

/** Glass panel: translucent indigo, bright rim, top highlight, soft shadow. */
fun Modifier.navaGlass(cornerDp: Int = 24, alpha: Float = 0.65f): Modifier =
    auroraGlass(cornerDp, alpha)

/** Raised neumorphic glass tile, as in the design's smart controls. */
fun Modifier.navaRaised(cornerDp: Int = 20): Modifier = navaGlass(cornerDp, alpha = 0.70f)

/** Recessed well inside a glass card (the heard-query strip in the photo). */
fun Modifier.navaInset(cornerDp: Int = 20): Modifier {
    val shape = RoundedCornerShape(cornerDp.dp)
    return this
        .clip(shape)
        .background(Nava.SurfaceLowest.copy(alpha = 0.72f))
        .background(
            Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent)
            )
        )
        .border(1.dp, Nava.OnSurface.copy(alpha = 0.10f), shape)
}


/**
 * Shared glass + soft-neumorphism system for every screen (rosa's prompt,
 * 2026-12-25): dusk bokeh backdrop, translucent smoky-indigo glass panels with
 * a bright top rim, recessed input wells, raised chips, and phosphor lime
 * reserved for voice and active states. Mounted on the existing logic of
 * each screen; no destination, handler or stored data changes.
 */
/** Shared Aurora Material theme; existing Persian layout direction is retained. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassTheme(content: @Composable () -> Unit) {
    AuroraMaterialTheme {
        // No stretch overscroll: on rosa's phone it distorted the room
        // toggle and pulled the card below it out of place (0.10.111).
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Rtl,
            LocalOverscrollConfiguration provides null
        ) { content() }
    }
}

/**
 * Full glass screen shell: RTL, glass theme and the dusk bokeh backdrop
 * behind the screen's existing content. The screen root must be
 * transparent so the backdrop shows through the glass panels.
 */
@Composable
fun GlassScreen(content: @Composable () -> Unit) {
    GlassTheme {
        Box(Modifier.fillMaxSize()) {
            NavaBackdrop()
            content()
        }
    }
}

/**
 * Phosphor-lime voice command bar from the design prompt. Lime is used
 * only here and for active states; the tap opens the existing voice
 * screen, exactly like the home microphone.
 */
@Composable
fun GlassVoiceBar(onVoice: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .navaGlass(cornerDp = 999, alpha = 0.75f)
            .clickable { onVoice() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Nava.PrimaryContainer),
            contentAlignment = Alignment.Center
        ) { AuroraIllustration(AuroraArt.MIC, Modifier.size(36.dp)) }
        Text(
            "دستور صوتی",
            color = Nava.Primary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            "بگو چه می‌خواهی",
            color = Nava.OnSurfaceVariant,
            fontSize = 12.sp
        )
    }
}

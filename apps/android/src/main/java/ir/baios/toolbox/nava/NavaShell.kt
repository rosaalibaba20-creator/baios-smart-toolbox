package ir.baios.toolbox.nava

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * «نوا» glass + neumorphic shell given by rosa (2026-12-25), mounted on the
 * existing logic of the home and voice screens. Colours and shadows come
 * from her design file; the warm dusk bokeh backdrop is drawn on the phone
 * (no external image is loaded) and the glass is the light native version:
 * translucent plum surfaces, bright rim and soft shadow, without a real
 * backdrop blur library.
 */
object Nava {
    val Background = Color(0xFF1A1015)
    val SurfaceLowest = Color(0xFF150B10)
    val SurfaceLow = Color(0xFF23191D)
    val SurfaceContainer = Color(0xFF271D21)
    val SurfaceHigh = Color(0xFF32272C)
    val SurfaceHighest = Color(0xFF3E3137)
    val OnSurface = Color(0xFFF1DDE4)
    val OnSurfaceVariant = Color(0xFFC4C9AF)
    val Primary = Color(0xFFE5FFA4)
    val PrimaryContainer = Color(0xFFB8E933)
    val OnPrimaryContainer = Color(0xFF4D6600)
    val Secondary = Color(0xFFF2B9B1)
    val OutlineVariant = Color(0xFF444935)
    val GlassBorder = OnSurface.copy(alpha = 0.15f)
}

/** Warm dusk bokeh backdrop from the design, drawn with gradients. */
@Composable
fun NavaBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF33202A), Nava.Background, Nava.SurfaceLowest)
                )
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Soft sunset orbs behind the glass.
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
                    listOf(Color(0xFFB8E933).copy(alpha = 0.13f), Color.Transparent),
                    center = Offset(w * 0.72f, h * 0.78f),
                    radius = w * 0.52f
                ),
                radius = w * 0.52f,
                center = Offset(w * 0.72f, h * 0.78f)
            )
            // Bokeh lights, like the photo rosa sent.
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
            // Dim veil so text on the glass stays readable.
            drawRect(Color(0xFF1A1015).copy(alpha = 0.38f))
        }
    }
}

/** Glass panel: translucent plum, bright rim, top highlight, soft shadow. */
fun Modifier.navaGlass(cornerDp: Int = 24, alpha: Float = 0.65f): Modifier {
    val shape = RoundedCornerShape(cornerDp.dp)
    return this
        .shadow(14.dp, shape, clip = false)
        .clip(shape)
        .background(Nava.SurfaceContainer.copy(alpha = alpha))
        .background(
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.09f), Color.Transparent)
            )
        )
        .border(1.dp, Nava.GlassBorder, shape)
}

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

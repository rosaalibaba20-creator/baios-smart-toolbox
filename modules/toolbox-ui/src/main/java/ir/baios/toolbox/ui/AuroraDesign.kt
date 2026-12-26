package ir.baios.toolbox.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * BAIOS Aurora Glass: one palette for the Android host and its reusable tools.
 * No data, routes or permissions are part of this design system.
 */
object AuroraPalette {
    val Ink = Color(0xFF10132D)
    val Panel = Color(0xFF232044)
    val Raised = Color(0xFF342D60)
    val Lowest = Color(0xFF13132E)
    val Text = Color(0xFFF8FAFC)
    val Muted = Color(0xFFD7DCEF)
    val Lime = Color(0xFFD9F875)
    val PaleLime = Color(0xFFE5FFA4)
    val Gold = Color(0xFFFFD580)
    val OnLime = Color(0xFF10132D)
    val Rose = Color(0xFFF2B9B1)
    val Cyan = Color(0xFF36DDEB)
    val Violet = Color(0xFF9364F5)
    val Rim = Color(0xFFD8B6FF).copy(alpha = .78f)
    // The denser reading plane protects Persian labels and numeric form results.
    val ReadingPanel = Panel.copy(alpha = .85f)
    val ReadingRaised = Raised.copy(alpha = .90f)
    val Inset = Lowest.copy(alpha = .88f)
}

/** Private local preference, independent of the active life/business room. */
object AuroraAppearance {
    private const val FILE = "baios_aurora_appearance"
    private const val KEY = "night"
    internal fun preferences(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun isNight(context: Context): Boolean = preferences(context).getBoolean(KEY, false)
    fun setNight(context: Context, enabled: Boolean) {
        preferences(context).edit().putBoolean(KEY, enabled).apply()
    }

    @Composable
    fun observeNight(): State<Boolean> {
        val context = LocalContext.current.applicationContext
        val prefs = remember(context) { preferences(context) }
        val state = remember(prefs) { mutableStateOf(prefs.getBoolean(KEY, false)) }
        DisposableEffect(prefs) {
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key == KEY) state.value = prefs.getBoolean(KEY, false)
            }
            prefs.registerOnSharedPreferenceChangeListener(listener)
            state.value = prefs.getBoolean(KEY, false)
            onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
        }
        return state
    }
}

/** One procedural background. No remote asset, animation loop or blur dependency. */
@Composable
fun AuroraAtmosphere(modifier: Modifier = Modifier, night: Boolean = AuroraAppearance.observeNight().value) {
    val colors = if (night) {
        listOf(Color(0xFF090C20), Color(0xFF101027), Color(0xFF070919))
    } else {
        listOf(Color(0xFF080B27), Color(0xFF171039), Color(0xFF100B30), Color(0xFF070C25))
    }
    Canvas(modifier.fillMaxSize().background(Brush.verticalGradient(colors))) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        fun glow(x: Float, y: Float, r: Float, hue: Color) {
            val center = Offset(w * x, h * y)
            drawCircle(Brush.radialGradient(listOf(hue, Color.Transparent), center, w * r), w * r, center)
        }
        glow(.16f, .09f, .51f, Color(0xFF9364F5).copy(alpha = if (night) .23f else .46f))
        glow(.91f, .32f, .65f, Color(0xFF6931CB).copy(alpha = if (night) .24f else .48f))
        glow(.10f, .76f, .51f, Color(0xFF36DDEB).copy(alpha = .23f))
        listOf(.08f to .12f, .32f to .04f, .66f to .15f, .91f to .08f, .88f to .55f, .13f to .48f, .78f to .78f)
            .forEachIndexed { i, point ->
                glow(point.first, point.second, .025f + (i % 3) * .014f,
                    Color(0xFFBAAAFF).copy(alpha = .27f))
            }
        // Fine aurora ribbons, drawn locally, behind the actual interactive controls.
        fun ribbon(y: Float, color: Color) {
            val path = Path().apply {
                moveTo(-w * .15f, h * (y + .14f))
                cubicTo(w * .25f, h * (y - .18f), w * .60f, h * (y + .14f), w * 1.15f, h * (y - .08f))
            }
            drawPath(path, color.copy(alpha = .06f), style = Stroke(width = 22.dp.toPx()))
            drawPath(path, color.copy(alpha = .13f), style = Stroke(width = 8.dp.toPx()))
            drawPath(path, color.copy(alpha = .37f), style = Stroke(width = 1.3.dp.toPx()))
        }
        ribbon(.18f, AuroraPalette.Violet)
        ribbon(.72f, AuroraPalette.Cyan)
        drawRect(AuroraPalette.Ink.copy(alpha = if (night) .42f else .15f))
    }
}


/** Layered jewel glass: actual reusable Compose surface, not a screenshot. */
fun Modifier.auroraGlass(cornerDp: Int = 24, alpha: Float = .70f, accent: Color = AuroraPalette.Violet): Modifier {
    val shape = RoundedCornerShape(cornerDp.dp)
    return this
        .shadow(8.dp, shape, clip = false, ambientColor = accent, spotColor = accent)
        .clip(shape)
        .background(Brush.linearGradient(listOf(
            accent.copy(alpha = .33f), AuroraPalette.Panel.copy(alpha = alpha), AuroraPalette.Lowest.copy(alpha = .93f)
        )))
        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = .13f), Color.Transparent, accent.copy(alpha = .15f))))
        .border(1.5.dp, Brush.linearGradient(listOf(
            Color.White.copy(alpha = .72f), accent.copy(alpha = .85f), AuroraPalette.Cyan.copy(alpha = .62f), accent
        )), shape)
}

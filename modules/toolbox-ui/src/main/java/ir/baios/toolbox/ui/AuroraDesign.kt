package ir.baios.toolbox.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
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
 * BIDE Aurora Glass: one palette for the Android host and its reusable tools.
 * No data, routes or permissions are part of this design system.
 */
object AuroraPalette {
    val Ink = Color(0xFF1C171E)
    val Panel = Color(0xFF392832)
    val Raised = Color(0xFF493642)
    val Lowest = Color(0xFF211923)
    val Text = Color(0xFFFFF7F1)
    val Muted = Color(0xFFD8CDDB)
    val Lime = Color(0xFFC8F45A)
    val PaleLime = Color(0xFFE5FFA4)
    val Gold = Color(0xFFF7CB82)
    val OnLime = Color(0xFF202B0B)
    val Rose = Color(0xFFF2B9B1)
    val Rim = Color.White.copy(alpha = .24f)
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
        listOf(Color(0xFF221B36), Color(0xFF20182B), Color(0xFF100F18))
    } else {
        listOf(Color(0xFFA4677F), Color(0xFFC18475), Color(0xFF45304E), Color(0xFF241721))
    }
    Canvas(modifier.fillMaxSize().background(Brush.verticalGradient(colors))) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        fun glow(x: Float, y: Float, r: Float, hue: Color) {
            val center = Offset(w * x, h * y)
            drawCircle(Brush.radialGradient(listOf(hue, Color.Transparent), center, w * r), w * r, center)
        }
        glow(.16f, .09f, .51f, Color(0xFFFFD39B).copy(alpha = if (night) .23f else .73f))
        glow(.91f, .32f, .65f, Color(0xFFD989E9).copy(alpha = if (night) .24f else .48f))
        glow(.10f, .76f, .51f, Color(0xFF759A95).copy(alpha = .23f))
        listOf(.08f to .12f, .32f to .04f, .66f to .15f, .91f to .08f, .88f to .55f, .13f to .48f, .78f to .78f)
            .forEachIndexed { i, point ->
                glow(point.first, point.second, .025f + (i % 3) * .014f,
                    Color(0xFFFFE2BA).copy(alpha = .27f))
            }
        // The background may remain visible; maintain a dark reading plane.
        drawRect(AuroraPalette.Ink.copy(alpha = if (night) .12f else .65f))
    }
}

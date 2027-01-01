package ir.baios.toolbox.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min
import org.junit.Assert.assertTrue
import org.junit.Test

class AuroraPaletteTest {
    private fun contrast(a: Color, b: Color): Float {
        val x = a.luminance()
        val y = b.luminance()
        return (max(x, y) + .05f) / (min(x, y) + .05f)
    }

    @Test fun primaryButtonForegroundHasMinimumTextContrast() {
        assertTrue(contrast(AuroraPalette.OnLime, AuroraPalette.Lime) >= 4.5f)
    }

    @Test fun readingSurfacesRemainLegibleEvenOverWhite() {
        listOf(AuroraPalette.ReadingPanel, AuroraPalette.ReadingRaised, AuroraPalette.Inset).forEach { panel ->
            val background = panel.compositeOver(Color.White)
            listOf(AuroraPalette.Text, AuroraPalette.Muted, AuroraPalette.Gold, AuroraPalette.Lime).forEach {
                assertTrue("Contrast below 4.5:1 for $it over $background", contrast(it, background) >= 4.5f)
            }
        }
    }
}

package pl.chodan.mieszkania.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorContrastTest {

    @Test
    fun `light scheme text colours reach 4_5 to 1`() {
        assertTextPairs(LightColors, LightExtraColors)
    }

    @Test
    fun `dark scheme text colours reach 4_5 to 1`() {
        assertTextPairs(DarkColors, DarkExtraColors)
    }

    @Test
    fun `on-primary and on-error-container reach 4_5 to 1 in both schemes`() {
        listOf(LightColors, DarkColors).forEach { scheme ->
            assertContrast("onPrimary/primary", scheme.onPrimary, scheme.primary)
            assertContrast("onErrorContainer/errorContainer", scheme.onErrorContainer, scheme.errorContainer)
        }
    }

    private fun assertTextPairs(scheme: ColorScheme, extra: ExtraColors) {
        assertContrast("onSurface/surface", scheme.onSurface, scheme.surface)
        assertContrast("onSurfaceVariant/surface", scheme.onSurfaceVariant, scheme.surface)
        assertContrast("onBackground/background", scheme.onBackground, scheme.background)
        assertContrast("muted/surface", extra.muted, scheme.surface)
    }

    private fun assertContrast(pair: String, foreground: Color, background: Color) {
        val ratio = contrastRatio(foreground, background)
        assertTrue("$pair contrast is $ratio, expected at least 4.5", ratio >= 4.5f)
    }

    private fun contrastRatio(first: Color, second: Color): Float {
        val lighter = maxOf(first.luminance(), second.luminance())
        val darker = minOf(first.luminance(), second.luminance())
        return (lighter + 0.05f) / (darker + 0.05f)
    }
}

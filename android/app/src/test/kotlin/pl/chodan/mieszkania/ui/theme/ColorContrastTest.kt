package pl.chodan.mieszkania.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorContrastTest {

    private val scheme = LightColors
    private val extra = LightExtraColors

    @Test
    fun `text colours reach 4_5 to 1 on their backgrounds`() {
        assertContrast("onSurface/surface", scheme.onSurface, scheme.surface)
        assertContrast("onSurfaceVariant/surface", scheme.onSurfaceVariant, scheme.surface)
        assertContrast("onBackground/background", scheme.onBackground, scheme.background)
        assertContrast("muted/surface", extra.muted, scheme.surface)
        assertContrast("onPrimary/primary", scheme.onPrimary, scheme.primary)
        assertContrast("onErrorContainer/errorContainer", scheme.onErrorContainer, scheme.errorContainer)
    }

    @Test
    fun `each status colour reaches 4_5 to 1 on its soft background`() {
        assertContrast("paid/paidSoft", extra.paid, extra.paidSoft)
        assertContrast("pending/pendingSoft", extra.pending, extra.pendingSoft)
        assertContrast("overdue/overdueSoft", extra.overdue, extra.overdueSoft)
        assertContrast("ended/endedSoft", extra.ended, extra.endedSoft)
        assertContrast("neutral/neutralSoft", scheme.onSurfaceVariant, extra.neutralSoft)
        assertContrast("accentDeep/accentSoft", scheme.onPrimaryContainer, scheme.primaryContainer)
    }

    @Test
    fun `on-ink colours and white reach 4_5 to 1 on ink`() {
        listOf(
            "onInkMuted" to extra.onInkMuted,
            "onInkSuccess" to extra.onInkSuccess,
            "onInkWarning" to extra.onInkWarning,
            "onInkDanger" to extra.onInkDanger,
            "white" to Color.White,
        ).forEach { (name, colour) -> assertContrast("$name/ink", colour, extra.ink) }
    }

    @Test
    fun `paid and overdue text reach 4_5 to 1 on surface`() {
        assertContrast("paid/surface", extra.paid, scheme.surface)
        assertContrast("overdue/surface", extra.overdue, scheme.surface)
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

package pl.chodan.mieszkania.ui.format

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyFormatTest {

    @Test
    fun `formats with decimal comma, NBSP grouping and the zl suffix`() {
        assertEquals("0,00 zł", formatPln(0.0))
        assertEquals("1 234,56 zł", formatPln(1234.56))
        assertEquals("-250,00 zł", formatPln(-250.0))
        assertEquals("1 000 000,00 zł", formatPln(1_000_000.0))
    }

    @Test
    fun `amounts below a thousand have no grouping and fractions keep two decimals`() {
        assertEquals("999,99 zł", formatPln(999.99))
        assertEquals("1 500,50 zł", formatPln(1500.5))
    }

    @Test
    fun `prefill text is plain decimal comma with two decimals and no grouping`() {
        assertEquals("1500,00", amountPrefillText(1500.0))
        assertEquals("1234,50", amountPrefillText(1234.5))
    }

    @Test
    fun `grosze round away the Double drift of money arithmetic`() {
        val remaining = 1234.56 - 450.45

        assertEquals(78411L, toGrosze(remaining))
        assertEquals(784.11, fromGrosze(toGrosze(remaining)), 0.0)
        assertEquals("784,11", amountPrefillText(remaining))
        assertEquals(30L, toGrosze(0.1 + 0.2))
    }
}

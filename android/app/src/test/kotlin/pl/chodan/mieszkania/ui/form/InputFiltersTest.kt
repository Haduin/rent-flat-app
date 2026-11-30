package pl.chodan.mieszkania.ui.form

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InputFiltersTest {

    @Test
    fun `amount filter accepts digits with one separator and up to two fraction digits`() {
        assertEquals("1234", filterAmountInput("123", "1234"))
        assertEquals("12,5", filterAmountInput("12,", "12,5"))
        assertEquals("12.50", filterAmountInput("12.5", "12.50"))
        assertEquals("", filterAmountInput("1", ""))
    }

    @Test
    fun `amount filter ignores input that breaks the rules`() {
        assertEquals("12,50", filterAmountInput("12,50", "12,501"))
        assertEquals("12,5", filterAmountInput("12,5", "12,5,"))
        assertEquals("12", filterAmountInput("12", "12a"))
        assertEquals("12", filterAmountInput("12", "-12"))
    }

    @Test
    fun `amount filter strips spaces, also non-breaking ones`() {
        assertEquals("1234,56", filterAmountInput("", "1 234,56"))
        assertEquals("1234,56", filterAmountInput("", "1 234,56"))
    }

    @Test
    fun `amount text parses to a Double with either separator`() {
        assertEquals(1234.56, parseAmount("1234,56")!!, 0.0)
        assertEquals(12.5, parseAmount("12.5")!!, 0.0)
        assertEquals(1500.0, parseAmount("1500,00")!!, 0.0)
        assertNull(parseAmount(""))
        assertNull(parseAmount(","))
    }

    @Test
    fun `day filter accepts at most two digits only`() {
        assertEquals("2", filterDayInput("", "2"))
        assertEquals("28", filterDayInput("2", "28"))
        assertEquals("28", filterDayInput("28", "281"))
        assertEquals("2", filterDayInput("2", "2,"))
        assertEquals("", filterDayInput("2", ""))
    }
}

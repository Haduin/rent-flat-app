package pl.chodan.mieszkania.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PolishPluralTest {

    private val forms = PolishForms(one = ONE, few = FEW, many = MANY)

    @Test
    fun `only exactly one takes the singular form`() {
        assertEquals(ONE, forms.forCount(1))
        assertEquals(MANY, forms.forCount(21))
    }

    @Test
    fun `counts ending in 2 to 4 take the few form`() {
        listOf(2, 4, 22, 102).forEach { assertEquals("count $it", FEW, forms.forCount(it)) }
    }

    @Test
    fun `zero, 5 and up, and the teens take the many form`() {
        listOf(0, 5, 11, 12, 14, 25, 112).forEach { assertEquals("count $it", MANY, forms.forCount(it)) }
    }

    private companion object {
        const val ONE = 1
        const val FEW = 2
        const val MANY = 3
    }
}

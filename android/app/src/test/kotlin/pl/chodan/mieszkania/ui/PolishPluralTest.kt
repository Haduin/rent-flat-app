package pl.chodan.mieszkania.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.chodan.mieszkania.R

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

    @Test
    fun `item forms pick pozycja, pozycje and pozycji`() {
        assertEquals(R.string.items_count_one, ITEM_FORMS.forCount(1))
        assertEquals(R.string.items_count_few, ITEM_FORMS.forCount(3))
        assertEquals(R.string.items_count_many, ITEM_FORMS.forCount(5))
    }

    private companion object {
        const val ONE = 1
        const val FEW = 2
        const val MANY = 3
    }
}

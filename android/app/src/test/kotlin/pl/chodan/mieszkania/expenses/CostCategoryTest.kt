package pl.chodan.mieszkania.expenses

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.api.models.ExpenseCategory
import pl.chodan.mieszkania.ui.components.BadgeTone

class CostCategoryTest {

    @Test
    fun `the categories keep the web select order with their labels and tones`() {
        assertEquals(
            listOf(
                Triple(ExpenseCategory.OWNER_RENT, R.string.cost_category_owner_rent, BadgeTone.Success),
                Triple(ExpenseCategory.UTILITY_WATER_COLD, R.string.cost_category_water_cold, BadgeTone.Warning),
                Triple(ExpenseCategory.UTILITY_WATER_HOT, R.string.cost_category_water_hot, BadgeTone.Warning),
                Triple(ExpenseCategory.UTILITY_ELECTRICITY, R.string.cost_category_electricity, BadgeTone.Warning),
                Triple(ExpenseCategory.UTILITY_GAS, R.string.cost_category_gas, BadgeTone.Warning),
                Triple(ExpenseCategory.TAX_ZUS, R.string.cost_category_zus, BadgeTone.Neutral),
                Triple(ExpenseCategory.TAX_PIT, R.string.cost_category_pit, BadgeTone.Neutral),
                Triple(ExpenseCategory.OTHER, R.string.cost_category_other, BadgeTone.Contrast),
            ),
            CostCategory.entries.map { Triple(it.toExpenseCategory(), it.label, it.tone) },
        )
    }

    @Test
    fun `every api category maps to a cost category and back`() {
        ExpenseCategory.entries.forEach { assertEquals(it, it.toCostCategory().toExpenseCategory()) }
    }
}

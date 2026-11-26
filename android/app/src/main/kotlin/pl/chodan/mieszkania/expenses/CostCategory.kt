package pl.chodan.mieszkania.expenses

import androidx.annotation.StringRes
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.api.models.ExpenseCategory
import pl.chodan.mieszkania.ui.components.BadgeTone

/** A cost category with its web label and badge tone, declared in the web select order. */
enum class CostCategory(@StringRes val label: Int, val tone: BadgeTone) {
    OwnerRent(R.string.cost_category_owner_rent, BadgeTone.Success),
    UtilityWaterCold(R.string.cost_category_water_cold, BadgeTone.Warning),
    UtilityWaterHot(R.string.cost_category_water_hot, BadgeTone.Warning),
    UtilityElectricity(R.string.cost_category_electricity, BadgeTone.Warning),
    UtilityGas(R.string.cost_category_gas, BadgeTone.Warning),
    TaxZus(R.string.cost_category_zus, BadgeTone.Neutral),
    TaxPit(R.string.cost_category_pit, BadgeTone.Neutral),
    Other(R.string.cost_category_other, BadgeTone.Contrast),
}

fun ExpenseCategory.toCostCategory(): CostCategory = when (this) {
    ExpenseCategory.OWNER_RENT -> CostCategory.OwnerRent
    ExpenseCategory.UTILITY_WATER_COLD -> CostCategory.UtilityWaterCold
    ExpenseCategory.UTILITY_WATER_HOT -> CostCategory.UtilityWaterHot
    ExpenseCategory.UTILITY_ELECTRICITY -> CostCategory.UtilityElectricity
    ExpenseCategory.UTILITY_GAS -> CostCategory.UtilityGas
    ExpenseCategory.TAX_ZUS -> CostCategory.TaxZus
    ExpenseCategory.TAX_PIT -> CostCategory.TaxPit
    ExpenseCategory.OTHER -> CostCategory.Other
}

fun CostCategory.toExpenseCategory(): ExpenseCategory = when (this) {
    CostCategory.OwnerRent -> ExpenseCategory.OWNER_RENT
    CostCategory.UtilityWaterCold -> ExpenseCategory.UTILITY_WATER_COLD
    CostCategory.UtilityWaterHot -> ExpenseCategory.UTILITY_WATER_HOT
    CostCategory.UtilityElectricity -> ExpenseCategory.UTILITY_ELECTRICITY
    CostCategory.UtilityGas -> ExpenseCategory.UTILITY_GAS
    CostCategory.TaxZus -> ExpenseCategory.TAX_ZUS
    CostCategory.TaxPit -> ExpenseCategory.TAX_PIT
    CostCategory.Other -> ExpenseCategory.OTHER
}

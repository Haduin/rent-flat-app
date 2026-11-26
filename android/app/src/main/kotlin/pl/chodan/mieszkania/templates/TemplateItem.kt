package pl.chodan.mieszkania.templates

import pl.chodan.mieszkania.expenses.CostCategory
import pl.chodan.mieszkania.expenses.CostScopeIds

/** UI model of one cost template; a general template has no apartment and no room. */
data class TemplateItem(
    val id: Int,
    val category: CostCategory,
    val amount: Double,
    val dayOfMonth: Int,
    val active: Boolean,
    val apartmentId: Int?,
    val apartmentName: String?,
    val roomId: Int?,
    val roomName: String?,
)

/** What both the create and the edit request send. */
data class TemplateValues(
    val category: CostCategory,
    val amount: Double,
    val dayOfMonth: Int,
    val scopeIds: CostScopeIds,
)

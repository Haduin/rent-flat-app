package pl.chodan.mieszkania.expenses

import java.time.LocalDate
import pl.chodan.mieszkania.ui.components.SettlementStatus

/** UI model of one operational cost of a month; a general cost has no apartment and no room. */
data class ExpenseItem(
    val id: Int,
    val category: CostCategory,
    val amount: Double,
    val status: SettlementStatus,
    val dueDate: String,
    val paidDate: String?,
    val apartmentName: String?,
    val roomName: String?,
    val invoiceNumber: String?,
    val description: String?,
    val fromTemplate: Boolean,
)

/** What both the add and the edit request send; [dueDate] decides the month the cost belongs to. */
data class ExpenseValues(
    val category: CostCategory,
    val amount: Double,
    val dueDate: LocalDate,
    val invoiceNumber: String?,
    val description: String?,
)

data class ExpenseConfirmation(val expenseId: Int, val paidDate: LocalDate, val paidAmount: Double)

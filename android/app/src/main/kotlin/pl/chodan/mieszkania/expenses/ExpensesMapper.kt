package pl.chodan.mieszkania.expenses

import androidx.annotation.StringRes
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.api.models.ExpenseConfirmationDTO
import pl.chodan.mieszkania.api.models.NewOperationalExpenseDTO
import pl.chodan.mieszkania.api.models.OperationalExpenseDTO
import pl.chodan.mieszkania.api.models.PaymentStatus
import pl.chodan.mieszkania.api.models.UpdateOperationalExpenseDTO
import pl.chodan.mieszkania.payments.toSettlementStatus
import pl.chodan.mieszkania.ui.components.SettlementItem
import pl.chodan.mieszkania.ui.components.SettlementStatus
import pl.chodan.mieszkania.ui.format.toIso
import pl.chodan.mieszkania.ui.state.UiText

private const val NO_VALUE = "-"
private const val TARGET_SEPARATOR = " · "

fun List<OperationalExpenseDTO>.toExpenseItems(): List<ExpenseItem> = map {
    ExpenseItem(
        id = it.id,
        category = it.category.toCostCategory(),
        amount = it.amount,
        status = it.status.toSettlementStatus(),
        dueDate = it.insertDate,
        paidDate = it.paidDate,
        apartmentName = it.apartmentDetails?.name,
        roomName = it.roomDetails?.roomName,
        invoiceNumber = it.invoiceNumber?.takeUnless(String::isEmpty),
        description = it.description?.takeUnless(String::isEmpty),
        fromTemplate = null != it.templateId,
    )
}

// A manually added cost starts unpaid and is confirmed like a generated one.
fun ExpenseValues.toNewExpenseDto(scopeIds: CostScopeIds) = NewOperationalExpenseDTO(
    insertDate = toIso(dueDate),
    amount = amount,
    category = category.toExpenseCategory(),
    status = PaymentStatus.PENDING,
    apartmentId = scopeIds.apartmentId,
    roomId = scopeIds.roomId,
    invoiceNumber = invoiceNumber,
    description = description,
)

fun ExpenseValues.toUpdateDto(expenseId: Int) = UpdateOperationalExpenseDTO(
    id = expenseId,
    insertDate = toIso(dueDate),
    amount = amount,
    category = category.toExpenseCategory(),
    invoiceNumber = invoiceNumber,
    description = description,
)

fun ExpenseConfirmation.toConfirmationDto() = ExpenseConfirmationDTO(
    expenseId = expenseId,
    paidDate = toIso(paidDate),
    payedAmount = paidAmount,
)

/** A card value (Mieszkanie, Pokój, Nr faktury) the cost lacks shows a dash. */
fun expensePlace(value: String?): String = value ?: NO_VALUE

/** The apartment and room joined, or "Ogólny" for a cost of the whole business. */
fun expenseTarget(expense: ExpenseItem): UiText =
    listOfNotNull(expense.apartmentName, expense.roomName)
        .filter(String::isNotEmpty)
        .joinToString(TARGET_SEPARATOR)
        .takeUnless(String::isEmpty)
        ?.let(UiText::Raw)
        ?: UiText.Resource(R.string.expenses_target_general)

fun canConfirmExpense(expense: ExpenseItem): Boolean =
    SettlementStatus.PAID != expense.status && SettlementStatus.CANCELLED != expense.status

@StringRes
fun expenseSource(expense: ExpenseItem): Int =
    if (expense.fromTemplate) R.string.expenses_source_template else R.string.expenses_source_manual

/** A cost has no partial payments, so only a paid one counts as settled. */
fun expenseSettlementItems(expenses: List<ExpenseItem>): List<SettlementItem> =
    expenses.map { SettlementItem(it.amount, it.status) }

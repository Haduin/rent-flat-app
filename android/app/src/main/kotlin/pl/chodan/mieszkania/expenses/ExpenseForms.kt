package pl.chodan.mieszkania.expenses

import java.time.LocalDate
import java.time.YearMonth
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.form.FieldState
import pl.chodan.mieszkania.ui.form.SubmittableForm
import pl.chodan.mieszkania.ui.form.optionalMaxLength
import pl.chodan.mieszkania.ui.form.parseAmount
import pl.chodan.mieszkania.ui.form.positiveAmount
import pl.chodan.mieszkania.ui.form.requiredDate
import pl.chodan.mieszkania.ui.form.submitFailure
import pl.chodan.mieszkania.ui.format.amountPrefillText
import pl.chodan.mieszkania.ui.format.parseIsoDate
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.UserMessage

enum class ExpenseField { Category, Amount, DueDate, Apartment, Room, Invoice, Description }

enum class ExpenseConfirmField { Date, Amount }

val EXPENSE_ADD_SERVER_FIELDS: Map<String, ExpenseField> = mapOf(
    "category" to ExpenseField.Category,
    "amount" to ExpenseField.Amount,
    "insertDate" to ExpenseField.DueDate,
    "apartmentId" to ExpenseField.Apartment,
    "roomId" to ExpenseField.Room,
    "invoiceNumber" to ExpenseField.Invoice,
    "description" to ExpenseField.Description,
)

val EXPENSE_EDIT_SERVER_FIELDS: Map<String, ExpenseField> = EXPENSE_ADD_SERVER_FIELDS - "apartmentId" - "roomId"

val EXPENSE_CONFIRM_SERVER_FIELDS: Map<String, ExpenseConfirmField> = mapOf(
    "paidDate" to ExpenseConfirmField.Date,
    "payedAmount" to ExpenseConfirmField.Amount,
)

/** Today when [month] is the current month, else its first day, so a new cost lands in the month on screen. */
fun defaultDueDate(month: YearMonth, today: LocalDate): LocalDate =
    if (YearMonth.from(today) == month) today else month.atDay(1)

fun validateExpenseCategory(category: CostCategory?): UiText? =
    if (null == category) UiText.Resource(R.string.cost_category_choose) else null

fun validateExpenseAmount(text: String): UiText? = positiveAmount(parseAmount(text))

fun validateExpenseDueDate(date: LocalDate?): UiText? =
    requiredDate(date, UiText.Resource(R.string.expenses_due_date_required))

fun validateExpenseInvoice(text: String): UiText? = optionalMaxLength(text)

fun validateExpensePaidDate(date: LocalDate?): UiText? =
    requiredDate(date, UiText.Resource(R.string.expenses_paid_date_required))

// The description has no rule; it is optional and unbounded, as on web.
private val NO_RULE: (String) -> UiText? = { null }

private fun String.trimmedOrNull(): String? = trim().takeUnless(String::isEmpty)

/** The Potwierdź form (web `ConfirmExpenseDialog`): the paid date and amount of one cost. */
data class ExpenseConfirmFormState(
    val expense: ExpenseItem,
    val date: FieldState<LocalDate?>,
    val amount: FieldState<String>,
    override val inProgress: Boolean = false,
    val banner: UserMessage? = null,
) : SubmittableForm<ExpenseConfirmFormState, ExpenseConfirmation> {

    fun editDate(value: LocalDate?) = copy(date = date.edit(value, ::validateExpensePaidDate))

    fun editAmount(text: String) = copy(amount = amount.edit(text, ::validateExpenseAmount))

    fun blur(field: ExpenseConfirmField) = when (field) {
        ExpenseConfirmField.Date -> copy(date = date.blur(::validateExpensePaidDate))
        ExpenseConfirmField.Amount -> copy(amount = amount.blur(::validateExpenseAmount))
    }

    override fun submit() = copy(
        date = date.submit(::validateExpensePaidDate),
        amount = amount.submit(::validateExpenseAmount),
    )

    override fun toRequest(): ExpenseConfirmation? {
        val paidDate = date.value ?: return null
        if (null != validateExpenseAmount(amount.value)) return null
        return ExpenseConfirmation(expense.id, paidDate, checkNotNull(parseAmount(amount.value)))
    }

    override fun sending() = copy(inProgress = true, banner = null)

    override fun failed(result: ApiResult.Failure): ExpenseConfirmFormState {
        val failure = submitFailure(UiText.Resource(R.string.expenses_confirm_failed), result, EXPENSE_CONFIRM_SERVER_FIELDS)
        val errors = failure.fieldErrors
        return copy(
            inProgress = false,
            banner = failure.banner,
            date = errors[ExpenseConfirmField.Date]?.let(date::withServerError) ?: date,
            amount = errors[ExpenseConfirmField.Amount]?.let(amount::withServerError) ?: amount,
        )
    }
}

fun expenseConfirmForm(expense: ExpenseItem, today: LocalDate) = ExpenseConfirmFormState(
    expense = expense,
    date = FieldState(today),
    amount = FieldState(amountPrefillText(expense.amount)),
)

sealed interface ExpenseFormTarget {
    data class New(val defaultDueDate: LocalDate) : ExpenseFormTarget
    data class Edit(val expense: ExpenseItem) : ExpenseFormTarget
}

sealed interface ExpenseRequest {
    val values: ExpenseValues

    data class Create(override val values: ExpenseValues, val scopeIds: CostScopeIds) : ExpenseRequest
    data class Update(val expenseId: Int, override val values: ExpenseValues) : ExpenseRequest
}

/** The Dodaj koszt and Edytuj koszt forms (web `AddExpenseDialog`, `EditExpenseDialog`); only a new cost picks its scope. */
data class ExpenseFormState(
    val target: ExpenseFormTarget,
    val category: FieldState<CostCategory?>,
    val amount: FieldState<String>,
    val dueDate: FieldState<LocalDate?>,
    val scope: CostScopeState,
    val invoice: FieldState<String>,
    val description: FieldState<String>,
    override val inProgress: Boolean = false,
    val banner: UserMessage? = null,
) : SubmittableForm<ExpenseFormState, ExpenseRequest> {

    val isNew: Boolean get() = target is ExpenseFormTarget.New

    fun selectCategory(value: CostCategory) = copy(category = category.edit(value, ::validateExpenseCategory))

    fun editAmount(text: String) = copy(amount = amount.edit(text, ::validateExpenseAmount))

    fun editDueDate(value: LocalDate?) = copy(dueDate = dueDate.edit(value, ::validateExpenseDueDate))

    fun editInvoice(text: String) = copy(invoice = invoice.edit(text, ::validateExpenseInvoice))

    fun editDescription(text: String) = copy(description = description.edit(text, NO_RULE))

    fun selectScope(value: CostScope) = copy(scope = scope.selectScope(value))

    fun selectApartment(apartmentId: Int) = copy(scope = scope.selectApartment(apartmentId))

    fun selectRoom(roomId: Int) = copy(scope = scope.selectRoom(roomId))

    fun withApartments(apartments: List<ScopeApartment>) = copy(scope = scope.withApartments(apartments))

    fun blur(field: ExpenseField) = when (field) {
        ExpenseField.Category -> copy(category = category.blur(::validateExpenseCategory))
        ExpenseField.Amount -> copy(amount = amount.blur(::validateExpenseAmount))
        ExpenseField.DueDate -> copy(dueDate = dueDate.blur(::validateExpenseDueDate))
        ExpenseField.Apartment -> copy(scope = scope.blurApartment())
        ExpenseField.Room -> copy(scope = scope.blurRoom())
        ExpenseField.Invoice -> copy(invoice = invoice.blur(::validateExpenseInvoice))
        ExpenseField.Description -> copy(description = description.blur(NO_RULE))
    }

    override fun submit() = copy(
        category = category.submit(::validateExpenseCategory),
        amount = amount.submit(::validateExpenseAmount),
        dueDate = dueDate.submit(::validateExpenseDueDate),
        scope = if (isNew) scope.submit() else scope,
        invoice = invoice.submit(::validateExpenseInvoice),
    )

    override fun toRequest(): ExpenseRequest? {
        val selectedCategory = category.value ?: return null
        val selectedDueDate = dueDate.value ?: return null
        if (null != validateExpenseAmount(amount.value) || null != validateExpenseInvoice(invoice.value)) return null
        val values = ExpenseValues(
            category = selectedCategory,
            amount = checkNotNull(parseAmount(amount.value)),
            dueDate = selectedDueDate,
            invoiceNumber = invoice.value.trimmedOrNull(),
            description = description.value.trimmedOrNull(),
        )
        return when (target) {
            is ExpenseFormTarget.New -> if (scope.isValid) ExpenseRequest.Create(values, scope.ids) else null
            is ExpenseFormTarget.Edit -> ExpenseRequest.Update(target.expense.id, values)
        }
    }

    override fun sending() = copy(inProgress = true, banner = null)

    override fun failed(result: ApiResult.Failure): ExpenseFormState {
        val failure = if (isNew) {
            submitFailure(UiText.Resource(R.string.expenses_create_failed), result, EXPENSE_ADD_SERVER_FIELDS)
        } else {
            submitFailure(UiText.Resource(R.string.expenses_update_failed), result, EXPENSE_EDIT_SERVER_FIELDS)
        }
        val errors = failure.fieldErrors
        return copy(
            inProgress = false,
            banner = failure.banner,
            category = errors[ExpenseField.Category]?.let(category::withServerError) ?: category,
            amount = errors[ExpenseField.Amount]?.let(amount::withServerError) ?: amount,
            dueDate = errors[ExpenseField.DueDate]?.let(dueDate::withServerError) ?: dueDate,
            scope = scope.withServerErrors(errors[ExpenseField.Apartment], errors[ExpenseField.Room]),
            invoice = errors[ExpenseField.Invoice]?.let(invoice::withServerError) ?: invoice,
            description = errors[ExpenseField.Description]?.let(description::withServerError) ?: description,
        )
    }
}

fun expenseForm(target: ExpenseFormTarget): ExpenseFormState {
    val expense = (target as? ExpenseFormTarget.Edit)?.expense
    return ExpenseFormState(
        target = target,
        category = FieldState(expense?.category),
        amount = FieldState(expense?.amount?.let(::amountPrefillText).orEmpty()),
        dueDate = FieldState(
            when (target) {
                is ExpenseFormTarget.New -> target.defaultDueDate
                is ExpenseFormTarget.Edit -> parseIsoDate(target.expense.dueDate)
            },
        ),
        scope = costScopeState(),
        invoice = FieldState(expense?.invoiceNumber.orEmpty()),
        description = FieldState(expense?.description.orEmpty()),
    )
}

package pl.chodan.mieszkania.expenses

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.components.SettlementStatus
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.UserMessage

class ExpenseFormsTest {

    private val today = LocalDate.of(2026, 11, 24)
    private val apartments = listOf(ScopeApartment(1, "Mokotów", listOf(ScopeRoom(3, "Pokój 1"))))
    private val expense = ExpenseItem(
        id = 12,
        category = CostCategory.UtilityElectricity,
        amount = 1500.0,
        status = SettlementStatus.PENDING,
        dueDate = "2026-11-05",
        paidDate = null,
        apartmentName = "Mokotów",
        roomName = "Pokój 1",
        invoiceNumber = "FV/1",
        description = null,
        fromTemplate = true,
    )

    private fun newForm() = expenseForm(ExpenseFormTarget.New(today)).withApartments(apartments)

    @Test
    fun `the default due date is today in the current month, else the first day of the shown month`() {
        assertEquals(today, defaultDueDate(YearMonth.of(2026, 11), today))
        assertEquals(LocalDate.of(2026, 9, 1), defaultDueDate(YearMonth.of(2026, 9), today))
        assertEquals(LocalDate.of(2027, 1, 1), defaultDueDate(YearMonth.of(2027, 1), today))
    }

    @Test
    fun `the confirm form starts with today and the amount, and requires a date and a positive amount`() {
        val form = expenseConfirmForm(expense, today)
        assertEquals(today, form.date.value)
        assertEquals("1500,00", form.amount.value)
        assertEquals(ExpenseConfirmation(12, today, 1500.0), form.submit().toRequest())

        val invalid = form.editDate(null).editAmount("0").submit()
        assertNull(invalid.toRequest())
        assertEquals(UiText.Resource(R.string.expenses_paid_date_required), invalid.date.visibleError)
        assertEquals(UiText.Resource(R.string.form_amount_positive), invalid.amount.visibleError)
    }

    @Test
    fun `an empty add submit requires the category and the amount and keeps the default due date`() {
        val submitted = newForm().submit()

        assertNull(submitted.toRequest())
        assertEquals(today, submitted.dueDate.value)
        assertEquals(UiText.Resource(R.string.cost_category_choose), submitted.category.visibleError)
        assertEquals(UiText.Resource(R.string.form_amount_required), submitted.amount.visibleError)
        assertNull(submitted.dueDate.visibleError)
        assertEquals(
            UiText.Resource(R.string.expenses_due_date_required),
            submitted.editDueDate(null).dueDate.visibleError,
        )
    }

    @Test
    fun `the invoice number is optional up to 255 characters`() {
        assertNull(validateExpenseInvoice(""))
        assertNull(validateExpenseInvoice("x".repeat(255)))
        assertEquals(UiText.Resource(R.string.form_text_too_long, listOf(255)), validateExpenseInvoice("x".repeat(256)))

        val tooLong = newForm().selectCategory(CostCategory.Other).editAmount("10").editInvoice("x".repeat(256)).submit()
        assertNull(tooLong.toRequest())
    }

    @Test
    fun `add sends the scope ids and the trimmed invoice and description or null`() {
        val request = newForm()
            .selectCategory(CostCategory.UtilityGas)
            .editAmount("99,9")
            .selectScope(CostScope.Room)
            .selectApartment(1)
            .selectRoom(3)
            .editInvoice("  FV 7 ")
            .editDescription("   ")
            .submit()
            .toRequest()

        assertEquals(
            ExpenseRequest.Create(
                ExpenseValues(CostCategory.UtilityGas, 99.9, today, "FV 7", null),
                CostScopeIds(1, 3),
            ),
            request,
        )
    }

    @Test
    fun `a room scope without a room blocks the add request`() {
        val form = newForm().selectCategory(CostCategory.Other).editAmount("10").selectScope(CostScope.Room).selectApartment(1).submit()

        assertNull(form.toRequest())
        assertEquals(UiText.Resource(R.string.cost_scope_room_required), form.scope.room.visibleError)
    }

    @Test
    fun `edit prefills the expense and sends its id with the changed values`() {
        val form = expenseForm(ExpenseFormTarget.Edit(expense))
        assertEquals(CostCategory.UtilityElectricity, form.category.value)
        assertEquals("1500,00", form.amount.value)
        assertEquals(LocalDate.of(2026, 11, 5), form.dueDate.value)
        assertEquals("FV/1", form.invoice.value)
        assertEquals("", form.description.value)

        val request = form.editDueDate(LocalDate.of(2026, 12, 5)).editDescription(" Nowy licznik ").submit().toRequest()

        assertEquals(
            ExpenseRequest.Update(
                12,
                ExpenseValues(CostCategory.UtilityElectricity, 1500.0, LocalDate.of(2026, 12, 5), "FV/1", "Nowy licznik"),
            ),
            request,
        )
    }

    @Test
    fun `the server field maps translate the dto properties of each form`() {
        assertEquals(
            mapOf(
                "category" to ExpenseField.Category,
                "amount" to ExpenseField.Amount,
                "insertDate" to ExpenseField.DueDate,
                "apartmentId" to ExpenseField.Apartment,
                "roomId" to ExpenseField.Room,
                "invoiceNumber" to ExpenseField.Invoice,
                "description" to ExpenseField.Description,
            ),
            EXPENSE_ADD_SERVER_FIELDS,
        )
        assertEquals(EXPENSE_ADD_SERVER_FIELDS - "apartmentId" - "roomId", EXPENSE_EDIT_SERVER_FIELDS)
        assertEquals(
            mapOf("paidDate" to ExpenseConfirmField.Date, "payedAmount" to ExpenseConfirmField.Amount),
            EXPENSE_CONFIRM_SERVER_FIELDS,
        )
    }

    @Test
    fun `a failed edit puts the mapped detail under its field and the rest in the banner`() {
        val failure = ApiResult.ServerError(
            "VALIDATION_FAILED",
            "Nieprawidłowe dane",
            listOf("insertDate: Nieprawidłowa data", "Podaj co najmniej jedno pole do zmiany"),
        )
        val failed = expenseForm(ExpenseFormTarget.Edit(expense)).submit().sending().failed(failure)

        assertEquals(false, failed.inProgress)
        assertEquals(UiText.Raw("Nieprawidłowa data"), failed.dueDate.visibleError)
        assertEquals(
            UserMessage(
                UiText.Resource(R.string.expenses_update_failed),
                UiText.Raw("Nieprawidłowe dane: Podaj co najmniej jedno pole do zmiany"),
            ),
            failed.banner,
        )
    }
}

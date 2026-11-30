package pl.chodan.mieszkania.templates

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.api.models.AddExpenseTemplateRequest
import pl.chodan.mieszkania.api.models.ExpenseCategory
import pl.chodan.mieszkania.api.models.UpdateExpenseTemplate
import pl.chodan.mieszkania.expenses.CostCategory
import pl.chodan.mieszkania.expenses.CostScope
import pl.chodan.mieszkania.expenses.CostScopeIds
import pl.chodan.mieszkania.expenses.ScopeApartment
import pl.chodan.mieszkania.expenses.ScopeRoom
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.mapServerErrors

class TemplateFormsTest {

    private val apartments = listOf(ScopeApartment(1, "Mokotów", listOf(ScopeRoom(3, "Pokój 1"))))
    private val roomTemplate = TemplateItem(2, CostCategory.UtilityElectricity, 80.0, 5, true, 1, "Mokotów", 3, "Pokój 1")

    @Test
    fun `an empty submit requires the category and the amount and keeps the default day`() {
        val submitted = templateForm(TemplateFormTarget.New).submit()

        assertNull(submitted.toRequest())
        assertEquals("10", submitted.day.value)
        assertEquals(UiText.Resource(R.string.cost_category_choose), submitted.category.visibleError)
        assertEquals(UiText.Resource(R.string.form_amount_required), submitted.amount.visibleError)
        assertNull(submitted.day.visibleError)
    }

    @Test
    fun `the amount must be positive and the day between 1 and 31`() {
        assertEquals(UiText.Resource(R.string.form_amount_positive), validateTemplateAmount("0"))
        assertNull(validateTemplateAmount("12,5"))
        assertEquals(UiText.Resource(R.string.templates_day_required), validateTemplateDay(""))
        assertEquals(UiText.Resource(R.string.form_day_range, listOf(31)), validateTemplateDay("32"))
        assertNull(validateTemplateDay("31"))
    }

    @Test
    fun `the scope rules block the request until an apartment and a room are chosen`() {
        val form = templateForm(TemplateFormTarget.New)
            .withApartments(apartments)
            .selectCategory(CostCategory.Other)
            .editAmount("100")
            .selectScope(CostScope.Room)
            .submit()

        assertNull(form.toRequest())
        assertEquals(UiText.Resource(R.string.cost_scope_apartment_required), form.scope.apartment.visibleError)
        assertEquals(
            TemplateValues(CostCategory.Other, 100.0, 10, CostScopeIds(1, 3)),
            (form.selectApartment(1).selectRoom(3).toRequest() as TemplateRequest.Create).values,
        )
    }

    @Test
    fun `create and edit send the day as text and the scope ids`() {
        val edit = templateForm(TemplateFormTarget.Edit(roomTemplate))
        assertEquals("80,00", edit.amount.value)
        assertEquals(CostScope.Room, edit.scope.scope)

        val request = edit.editDay("15").submit().toRequest() as TemplateRequest.Update
        assertEquals(2, request.templateId)

        assertEquals(
            UpdateExpenseTemplate(apartmentId = 1, roomId = 3, amount = 80.0, category = ExpenseCategory.UTILITY_ELECTRICITY, expenseDate = "15"),
            request.values.toUpdateRequest(),
        )
        assertEquals(
            AddExpenseTemplateRequest(80.0, ExpenseCategory.UTILITY_ELECTRICITY, "15", 1, 3),
            request.values.toAddRequest(),
        )
    }

    @Test
    fun `the server fields map to the template form fields`() {
        val error = ApiResult.ServerError(
            "VALIDATION_FAILED",
            "Nieprawidłowe dane",
            listOf("category: a", "amount: b", "expenseDate: c", "apartmentId: d", "roomId: e"),
        )

        val errors = mapServerErrors(UiText.Raw("summary"), error, TEMPLATE_SERVER_FIELDS)

        assertEquals(
            mapOf(
                TemplateField.Category to UiText.Raw("a"),
                TemplateField.Amount to UiText.Raw("b"),
                TemplateField.Day to UiText.Raw("c"),
                TemplateField.Apartment to UiText.Raw("d"),
                TemplateField.Room to UiText.Raw("e"),
            ),
            errors.fieldErrors,
        )
    }
}

package pl.chodan.mieszkania.templates

import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.expenses.CostCategory
import pl.chodan.mieszkania.expenses.CostScope
import pl.chodan.mieszkania.expenses.CostScopeState
import pl.chodan.mieszkania.expenses.ScopeApartment
import pl.chodan.mieszkania.expenses.costScopeState
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.form.FieldState
import pl.chodan.mieszkania.ui.form.SubmittableForm
import pl.chodan.mieszkania.ui.form.dayOfMonth
import pl.chodan.mieszkania.ui.form.parseAmount
import pl.chodan.mieszkania.ui.form.positiveAmount
import pl.chodan.mieszkania.ui.form.submitFailure
import pl.chodan.mieszkania.ui.format.amountPrefillText
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.UserMessage

private const val DEFAULT_DAY_OF_MONTH = 10
private const val MAX_DAY_OF_MONTH = 31

enum class TemplateField { Category, Amount, Day, Apartment, Room }

val TEMPLATE_SERVER_FIELDS: Map<String, TemplateField> = mapOf(
    "category" to TemplateField.Category,
    "amount" to TemplateField.Amount,
    "expenseDate" to TemplateField.Day,
    "apartmentId" to TemplateField.Apartment,
    "roomId" to TemplateField.Room,
)

fun validateTemplateCategory(category: CostCategory?): UiText? =
    if (null == category) UiText.Resource(R.string.cost_category_choose) else null

fun validateTemplateAmount(text: String): UiText? = positiveAmount(parseAmount(text))

fun validateTemplateDay(text: String): UiText? =
    dayOfMonth(text.toIntOrNull(), UiText.Resource(R.string.templates_day_required), MAX_DAY_OF_MONTH)

sealed interface TemplateFormTarget {
    data object New : TemplateFormTarget
    data class Edit(val template: TemplateItem) : TemplateFormTarget
}

sealed interface TemplateRequest {
    val values: TemplateValues

    data class Create(override val values: TemplateValues) : TemplateRequest
    data class Update(val templateId: Int, override val values: TemplateValues) : TemplateRequest
}

/**
 * The add and edit template form (web `ExpenseTemplateDialog`). Narrowing an edited template to Ogólny sends null
 * ids, which the backend ignores (a known limitation, same as web).
 */
data class TemplateFormState(
    val target: TemplateFormTarget,
    val category: FieldState<CostCategory?>,
    val amount: FieldState<String>,
    val day: FieldState<String>,
    val scope: CostScopeState,
    override val inProgress: Boolean = false,
    val banner: UserMessage? = null,
) : SubmittableForm<TemplateFormState, TemplateRequest> {

    fun selectCategory(value: CostCategory) = copy(category = category.edit(value, ::validateTemplateCategory))

    fun editAmount(text: String) = copy(amount = amount.edit(text, ::validateTemplateAmount))

    fun editDay(text: String) = copy(day = day.edit(text, ::validateTemplateDay))

    fun selectScope(value: CostScope) = copy(scope = scope.selectScope(value))

    fun selectApartment(apartmentId: Int) = copy(scope = scope.selectApartment(apartmentId))

    fun selectRoom(roomId: Int) = copy(scope = scope.selectRoom(roomId))

    fun withApartments(apartments: List<ScopeApartment>) = copy(scope = scope.withApartments(apartments))

    fun blur(field: TemplateField) = when (field) {
        TemplateField.Category -> copy(category = category.blur(::validateTemplateCategory))
        TemplateField.Amount -> copy(amount = amount.blur(::validateTemplateAmount))
        TemplateField.Day -> copy(day = day.blur(::validateTemplateDay))
        TemplateField.Apartment -> copy(scope = scope.blurApartment())
        TemplateField.Room -> copy(scope = scope.blurRoom())
    }

    override fun submit() = copy(
        category = category.submit(::validateTemplateCategory),
        amount = amount.submit(::validateTemplateAmount),
        day = day.submit(::validateTemplateDay),
        scope = scope.submit(),
    )

    override fun toRequest(): TemplateRequest? {
        val selectedCategory = category.value ?: return null
        if (null != validateTemplateAmount(amount.value) || null != validateTemplateDay(day.value) || !scope.isValid) {
            return null
        }
        val values = TemplateValues(selectedCategory, checkNotNull(parseAmount(amount.value)), day.value.toInt(), scope.ids)
        return when (target) {
            TemplateFormTarget.New -> TemplateRequest.Create(values)
            is TemplateFormTarget.Edit -> TemplateRequest.Update(target.template.id, values)
        }
    }

    override fun sending() = copy(inProgress = true, banner = null)

    override fun failed(result: ApiResult.Failure): TemplateFormState {
        val summary = UiText.Resource(
            when (target) {
                TemplateFormTarget.New -> R.string.templates_create_failed
                is TemplateFormTarget.Edit -> R.string.templates_update_failed
            },
        )
        val failure = submitFailure(summary, result, TEMPLATE_SERVER_FIELDS)
        val errors = failure.fieldErrors
        return copy(
            inProgress = false,
            banner = failure.banner,
            category = errors[TemplateField.Category]?.let(category::withServerError) ?: category,
            amount = errors[TemplateField.Amount]?.let(amount::withServerError) ?: amount,
            day = errors[TemplateField.Day]?.let(day::withServerError) ?: day,
            scope = scope.withServerErrors(errors[TemplateField.Apartment], errors[TemplateField.Room]),
        )
    }
}

fun templateForm(target: TemplateFormTarget): TemplateFormState {
    val template = (target as? TemplateFormTarget.Edit)?.template
    return TemplateFormState(
        target = target,
        category = FieldState(template?.category),
        amount = FieldState(template?.amount?.let(::amountPrefillText).orEmpty()),
        day = FieldState((template?.dayOfMonth ?: DEFAULT_DAY_OF_MONTH).toString()),
        scope = costScopeState(template?.apartmentId, template?.roomId),
    )
}

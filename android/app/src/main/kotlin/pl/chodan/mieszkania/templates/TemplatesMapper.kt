package pl.chodan.mieszkania.templates

import androidx.annotation.StringRes
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.api.models.AddExpenseTemplateRequest
import pl.chodan.mieszkania.api.models.OperationalExpenseTemplateResponse
import pl.chodan.mieszkania.api.models.UpdateExpenseTemplate
import pl.chodan.mieszkania.expenses.toCostCategory
import pl.chodan.mieszkania.expenses.toExpenseCategory
import pl.chodan.mieszkania.ui.components.BadgeTone
import pl.chodan.mieszkania.ui.state.UiText

private const val NO_PLACE = "-"

fun List<OperationalExpenseTemplateResponse>.toTemplateItems(): List<TemplateItem> = map {
    TemplateItem(
        id = it.id,
        category = it.category.toCostCategory(),
        amount = it.amount,
        dayOfMonth = it.dayOfMonth,
        active = it.active,
        apartmentId = it.apartment?.id,
        apartmentName = it.apartment?.name,
        roomId = it.room?.id,
        roomName = it.room?.name,
    )
}

// The backend takes the day of the month as text in `expenseDate`.
fun TemplateValues.toAddRequest() = AddExpenseTemplateRequest(
    amount = amount,
    category = category.toExpenseCategory(),
    expenseDate = dayOfMonth.toString(),
    apartmentId = scopeIds.apartmentId,
    roomId = scopeIds.roomId,
)

fun TemplateValues.toUpdateRequest() = UpdateExpenseTemplate(
    apartmentId = scopeIds.apartmentId,
    roomId = scopeIds.roomId,
    amount = amount,
    category = category.toExpenseCategory(),
    expenseDate = dayOfMonth.toString(),
)

/** The Mieszkanie or Pokój card value; a template without one shows a dash. */
fun templatePlace(name: String?): String = name ?: NO_PLACE

fun templateDayLabel(dayOfMonth: Int): UiText = UiText.Resource(R.string.templates_day_of_month, listOf(dayOfMonth))

data class TemplateStatusBadge(@StringRes val label: Int, val tone: BadgeTone)

fun templateStatusBadge(template: TemplateItem): TemplateStatusBadge = if (template.active) {
    TemplateStatusBadge(R.string.templates_status_active, BadgeTone.Success)
} else {
    TemplateStatusBadge(R.string.templates_status_inactive, BadgeTone.Neutral)
}

/** What the disable confirm names in brackets: the room, else the apartment, else "ogólny". */
fun templateDisableTarget(template: TemplateItem): UiText =
    (template.roomName ?: template.apartmentName)?.let(UiText::Raw) ?: UiText.Resource(R.string.templates_disable_general)

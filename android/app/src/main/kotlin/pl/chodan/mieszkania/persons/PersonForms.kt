package pl.chodan.mieszkania.persons

import androidx.annotation.StringRes
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.form.FieldState
import pl.chodan.mieszkania.ui.form.SubmittableForm
import pl.chodan.mieszkania.ui.form.requiredText
import pl.chodan.mieszkania.ui.form.submitFailure
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.UserMessage

/** The person form fields in web order, each with its label and required message. */
enum class PersonField(@StringRes val label: Int, @StringRes val requiredMessage: Int) {
    FirstName(R.string.persons_first_name, R.string.persons_first_name_required),
    LastName(R.string.persons_last_name, R.string.persons_last_name_required),
    DocumentNumber(R.string.persons_document, R.string.persons_document_required),
    Nationality(R.string.persons_nationality, R.string.persons_nationality_required),
}

val PERSON_SERVER_FIELDS: Map<String, PersonField> = mapOf(
    "firstName" to PersonField.FirstName,
    "lastName" to PersonField.LastName,
    "documentNumber" to PersonField.DocumentNumber,
    "nationality" to PersonField.Nationality,
)

/** Every field is trimmed, required and at most 255 characters, as in web `PersonDialog`. */
fun validatePersonField(field: PersonField, value: String): UiText? =
    requiredText(value = value, requiredMessage = UiText.Resource(field.requiredMessage))

sealed interface PersonFormTarget {
    data object New : PersonFormTarget
    data class Edit(val person: PersonItem) : PersonFormTarget
}

/** What a valid submit sends; an update carries the person's current status, which the form does not change. */
sealed interface PersonRequest {
    data class Create(val values: PersonValues) : PersonRequest
    data class Update(val personId: Int, val values: PersonValues, val status: String) : PersonRequest
}

data class PersonFormState(
    val target: PersonFormTarget,
    val fields: Map<PersonField, FieldState<String>>,
    override val inProgress: Boolean = false,
    val banner: UserMessage? = null,
) : SubmittableForm<PersonFormState, PersonRequest> {
    fun field(field: PersonField): FieldState<String> = fields.getValue(field)

    fun edit(field: PersonField, value: String) = change(field) { it.edit(value) { v -> validatePersonField(field, v) } }

    fun blur(field: PersonField) = change(field) { it.blur { v -> validatePersonField(field, v) } }

    override fun submit() =
        copy(fields = fields.mapValues { (field, state) -> state.submit { validatePersonField(field, it) } })

    /** The request for the trimmed values, or null while any field is invalid. */
    override fun toRequest(): PersonRequest? {
        if (fields.any { (field, state) -> null != validatePersonField(field, state.value) }) return null
        val values = PersonValues(
            firstName = trimmed(PersonField.FirstName),
            lastName = trimmed(PersonField.LastName),
            documentNumber = trimmed(PersonField.DocumentNumber),
            nationality = trimmed(PersonField.Nationality),
        )
        return when (target) {
            PersonFormTarget.New -> PersonRequest.Create(values)
            is PersonFormTarget.Edit -> PersonRequest.Update(target.person.id, values, target.person.status)
        }
    }

    override fun sending() = copy(inProgress = true, banner = null)

    override fun failed(result: ApiResult.Failure): PersonFormState {
        val summary = UiText.Resource(
            when (target) {
                PersonFormTarget.New -> R.string.persons_create_failed
                is PersonFormTarget.Edit -> R.string.persons_update_failed
            },
        )
        val errors = submitFailure(summary, result, PERSON_SERVER_FIELDS)
        return copy(
            inProgress = false,
            banner = errors.banner,
            fields = fields.mapValues { (field, state) -> errors.fieldErrors[field]?.let(state::withServerError) ?: state },
        )
    }

    private fun trimmed(field: PersonField) = field(field).value.trim()

    private fun change(field: PersonField, update: (FieldState<String>) -> FieldState<String>) =
        copy(fields = fields + (field to update(field(field))))
}

fun personForm(target: PersonFormTarget): PersonFormState {
    val person = (target as? PersonFormTarget.Edit)?.person
    val initial = mapOf(
        PersonField.FirstName to person?.firstName,
        PersonField.LastName to person?.lastName,
        PersonField.DocumentNumber to person?.documentNumber,
        PersonField.Nationality to person?.nationality,
    )
    return PersonFormState(target, initial.mapValues { (_, value) -> FieldState(value.orEmpty()) })
}

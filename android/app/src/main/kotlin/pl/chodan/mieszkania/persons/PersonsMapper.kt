package pl.chodan.mieszkania.persons

import androidx.annotation.StringRes
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.api.models.CreatedPersonDTO
import pl.chodan.mieszkania.api.models.PersonDTO
import pl.chodan.mieszkania.api.models.UpdatePersonDTO
import pl.chodan.mieszkania.ui.components.BadgeTone

private const val NO_VALUE = "—"

fun List<PersonDTO>.toPersonItems(): List<PersonItem> = map {
    PersonItem(
        id = it.id,
        firstName = it.firstName,
        lastName = it.lastName,
        documentNumber = it.documentNumber,
        nationality = it.nationality,
        status = it.status,
    )
}

fun PersonValues.toCreatedPersonDto() = CreatedPersonDTO(
    firstName = firstName,
    lastName = lastName,
    documentNumber = documentNumber,
    nationality = nationality,
)

fun PersonValues.toUpdatePersonDto(status: String) = UpdatePersonDTO(
    firstName = firstName,
    lastName = lastName,
    documentNumber = documentNumber,
    nationality = nationality,
    status = status,
)

/** A card value; a missing one shows as a dash. */
fun personValue(value: String?): String = value ?: NO_VALUE

data class PersonStatusBadge(@StringRes val label: Int, val tone: BadgeTone)

fun personStatusBadge(person: PersonItem): PersonStatusBadge = if (person.isResident) {
    PersonStatusBadge(R.string.persons_status_resident, BadgeTone.Success)
} else {
    PersonStatusBadge(R.string.persons_status_non_resident, BadgeTone.Neutral)
}

package pl.chodan.mieszkania.persons

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.api.models.CreatedPersonDTO
import pl.chodan.mieszkania.api.models.PersonDTO
import pl.chodan.mieszkania.api.models.UpdatePersonDTO
import pl.chodan.mieszkania.ui.components.BadgeTone

class PersonsMapperTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val values = PersonValues(
        firstName = "TEST-android",
        lastName = "Osoba",
        documentNumber = "XY123",
        nationality = "polska",
    )

    private fun fixture(): List<PersonItem> =
        json.decodeFromString<List<PersonDTO>>(checkNotNull(javaClass.getResource("/persons-response.json")).readText())
            .toPersonItems()

    @Test
    fun `the persons fixture decodes into person items keeping the status`() {
        val persons = fixture()

        assertEquals(
            PersonItem(1, "Jan", "Kowalski", "ABC123456", "polska", "RESIDENT"),
            persons[0],
        )
        assertEquals(listOf("RESIDENT", "NON_RESIDENT", "RESIDENT"), persons.map { it.status })
        assertEquals("Olena Shevchenko", persons[1].fullName)
    }

    @Test
    fun `a resident is Aktualny in success and anyone else is Bez aktywnej umowy in neutral`() {
        val (resident, nonResident) = fixture()

        assertEquals(PersonStatusBadge(R.string.persons_status_resident, BadgeTone.Success), personStatusBadge(resident))
        assertEquals(PersonStatusBadge(R.string.persons_status_non_resident, BadgeTone.Neutral), personStatusBadge(nonResident))
    }

    @Test
    fun `missing document number and nationality show a dash`() {
        val anna = fixture()[2]

        assertEquals("—", personValue(anna.documentNumber))
        assertEquals("—", personValue(anna.nationality))
        assertEquals("ABC123456", personValue(fixture()[0].documentNumber))
    }

    @Test
    fun `the request DTOs carry the values and the update keeps the given status`() {
        assertEquals(CreatedPersonDTO("TEST-android", "Osoba", "XY123", "polska"), values.toCreatedPersonDto())
        assertEquals(UpdatePersonDTO("TEST-android", "Osoba", "XY123", "polska", "NON_RESIDENT"), values.toUpdatePersonDto("NON_RESIDENT"))
    }
}

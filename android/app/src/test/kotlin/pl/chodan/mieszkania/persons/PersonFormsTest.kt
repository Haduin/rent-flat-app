package pl.chodan.mieszkania.persons

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.mapServerErrors

class PersonFormsTest {

    private val olena = PersonItem(2, "Olena", "Shevchenko", null, "ukraińska", "NON_RESIDENT")

    private fun filled(target: PersonFormTarget) = personForm(target)
        .edit(PersonField.FirstName, "  TEST-android ")
        .edit(PersonField.LastName, " Osoba")
        .edit(PersonField.DocumentNumber, "XY123  ")
        .edit(PersonField.Nationality, " polska ")

    @Test
    fun `an empty submit shows the four required messages and gives no request`() {
        val submitted = personForm(PersonFormTarget.New).submit()

        assertNull(submitted.toRequest())
        assertEquals(
            listOf(
                UiText.Resource(R.string.persons_first_name_required),
                UiText.Resource(R.string.persons_last_name_required),
                UiText.Resource(R.string.persons_document_required),
                UiText.Resource(R.string.persons_nationality_required),
            ),
            PersonField.entries.map { submitted.field(it).visibleError },
        )
    }

    @Test
    fun `a value over 255 characters after trimming is too long`() {
        assertEquals(
            UiText.Resource(R.string.form_text_too_long, listOf(255)),
            validatePersonField(PersonField.Nationality, "a".repeat(256)),
        )
        assertNull(validatePersonField(PersonField.Nationality, "  " + "a".repeat(255) + "  "))
    }

    @Test
    fun `a field shows its error only after it lost focus`() {
        val form = personForm(PersonFormTarget.New).edit(PersonField.LastName, "")

        assertNull(form.field(PersonField.LastName).visibleError)
        assertEquals(
            UiText.Resource(R.string.persons_last_name_required),
            form.blur(PersonField.LastName).field(PersonField.LastName).visibleError,
        )
    }

    @Test
    fun `a new person request has the trimmed values`() {
        assertEquals(
            PersonRequest.Create(PersonValues("TEST-android", "Osoba", "XY123", "polska")),
            filled(PersonFormTarget.New).submit().toRequest(),
        )
    }

    @Test
    fun `the edit form is prefilled and its request keeps the current status`() {
        val form = personForm(PersonFormTarget.Edit(olena))

        assertEquals("Olena", form.field(PersonField.FirstName).value)
        assertEquals("", form.field(PersonField.DocumentNumber).value)
        assertEquals(
            PersonRequest.Update(2, PersonValues("TEST-android", "Osoba", "XY123", "polska"), "NON_RESIDENT"),
            filled(PersonFormTarget.Edit(olena)).submit().toRequest(),
        )
    }

    @Test
    fun `the server field names map to the same-named form fields`() {
        val error = ApiResult.ServerError(
            "VALIDATION_FAILED",
            "Nieprawidłowe dane",
            listOf("firstName: a", "lastName: b", "documentNumber: c", "nationality: d", "Podaj co najmniej jedno pole"),
        )

        val errors = mapServerErrors(UiText.Raw("summary"), error, PERSON_SERVER_FIELDS)

        assertEquals(
            mapOf(
                PersonField.FirstName to UiText.Raw("a"),
                PersonField.LastName to UiText.Raw("b"),
                PersonField.DocumentNumber to UiText.Raw("c"),
                PersonField.Nationality to UiText.Raw("d"),
            ),
            errors.fieldErrors,
        )
    }
}

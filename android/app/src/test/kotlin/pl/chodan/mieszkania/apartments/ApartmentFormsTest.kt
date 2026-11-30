package pl.chodan.mieszkania.apartments

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.mapServerErrors

class ApartmentFormsTest {

    @Test
    fun `a blank name is required`() {
        assertEquals(UiText.Resource(R.string.apartments_name_required), validateName("   "))
    }

    @Test
    fun `a name over 255 characters is too long, counted after trimming`() {
        assertEquals(UiText.Resource(R.string.form_name_too_long, listOf(255)), validateName("a".repeat(256)))
        assertNull(validateName("  " + "a".repeat(255) + "  "))
    }

    @Test
    fun `a submitted form gives the trimmed name`() {
        val form = nameForm(NameFormTarget.NewApartment).edit("  TEST Mieszkanie  ")

        assertEquals("TEST Mieszkanie", form.submit().validName)
    }

    @Test
    fun `an invalid submit shows the error and gives no name`() {
        val submitted = nameForm(NameFormTarget.NewRoom).submit()

        assertNull(submitted.validName)
        assertEquals(UiText.Resource(R.string.apartments_name_required), submitted.name.visibleError)
    }

    @Test
    fun `the server field name maps to the name field`() {
        val error = ApiResult.ServerError("VALIDATION_FAILED", "Nieprawidłowe dane", listOf("name: Nazwa jest za długa"))

        val errors = mapServerErrors(UiText.Raw("summary"), error, NAME_SERVER_FIELDS)

        assertEquals(mapOf(NameField.Name to UiText.Raw("Nazwa jest za długa")), errors.fieldErrors)
    }
}

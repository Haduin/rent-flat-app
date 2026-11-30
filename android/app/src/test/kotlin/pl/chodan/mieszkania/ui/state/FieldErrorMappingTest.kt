package pl.chodan.mieszkania.ui.state

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.network.ApiResult

class FieldErrorMappingTest {

    private enum class TestField { Date, Amount }

    private val serverFields = mapOf("paymentDate" to TestField.Date, "payedAmount" to TestField.Amount)
    private val summary = UiText.Raw("Nie udało się potwierdzić płatności")

    private fun validationFailure(vararg details: String) =
        ApiResult.ServerError("VALIDATION_FAILED", "Nieprawidłowe dane", details.toList())

    @Test
    fun `details naming a mapped field attach to that field`() {
        val errors = mapServerErrors(
            summary,
            validationFailure("paymentDate: Data jest wymagana", "payedAmount: Kwota musi być dodatnia"),
            serverFields,
        )

        assertEquals(
            mapOf(
                TestField.Date to UiText.Raw("Data jest wymagana"),
                TestField.Amount to UiText.Raw("Kwota musi być dodatnia"),
            ),
            errors.fieldErrors,
        )
        assertEquals(UserMessage(summary, UiText.Raw("Nieprawidłowe dane")), errors.banner)
    }

    @Test
    fun `unmapped and unprefixed details go to the banner only`() {
        val errors = mapServerErrors(
            summary,
            validationFailure("paymentDate: Data jest wymagana", "roomId: Nieznany pokój", "Podaj co najmniej jedno pole do zmiany"),
            serverFields,
        )

        assertEquals(mapOf(TestField.Date to UiText.Raw("Data jest wymagana")), errors.fieldErrors)
        assertEquals(
            UserMessage(summary, UiText.Raw("Nieprawidłowe dane: roomId: Nieznany pokój; Podaj co najmniej jedno pole do zmiany")),
            errors.banner,
        )
    }

    @Test
    fun `a validation failure without a message falls back to the invalid data text`() {
        val error = ApiResult.ServerError("VALIDATION_FAILED", null, listOf("Podaj co najmniej jedno pole do zmiany"))

        val errors = mapServerErrors(summary, error, serverFields)

        assertEquals(
            UserMessage(
                summary,
                UiText.Resource(R.string.common_invalid_data_with_details, listOf("Podaj co najmniej jedno pole do zmiany")),
            ),
            errors.banner,
        )
    }

    @Test
    fun `a domain error maps no fields and shows its message in the banner`() {
        val error = ApiResult.ServerError("PAYMENT_OVERPAID", "Kwota przekracza należność", listOf("payedAmount: za dużo"))

        val errors = mapServerErrors(summary, error, serverFields)

        assertEquals(emptyMap<TestField, UiText>(), errors.fieldErrors)
        assertEquals(UserMessage(summary, UiText.Raw("Kwota przekracza należność")), errors.banner)
    }
}

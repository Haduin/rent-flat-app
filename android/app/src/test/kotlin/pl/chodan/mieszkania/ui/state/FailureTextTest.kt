package pl.chodan.mieszkania.ui.state

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.network.ApiResult

class FailureTextTest {

    private val summary = UiText.Raw("Nie udało się zapisać")

    @Test
    fun `a server error with a message shows the summary and then the message`() {
        val result = ApiResult.ServerError("ROOM_OCCUPIED", "Pokój jest zajęty", emptyList())

        assertEquals(UserMessage(summary, UiText.Raw("Pokój jest zajęty")), failureMessage(summary, result))
    }

    @Test
    fun `a validation failure with details appends them to the message`() {
        val result = ApiResult.ServerError("VALIDATION_FAILED", "Nieprawidłowe dane", listOf("d1", "d2"))

        assertEquals(UiText.Raw("Nieprawidłowe dane: d1; d2"), failureDetail(result))
    }

    @Test
    fun `details of other codes are not appended`() {
        val result = ApiResult.ServerError("PAYMENT_OVERPAID", "Nadpłata", listOf("d1"))

        assertEquals(UiText.Raw("Nadpłata"), failureDetail(result))
    }

    @Test
    fun `a server error without a message shows the unexpected error text`() {
        val result = ApiResult.ServerError(null, null, emptyList())

        assertEquals(UiText.Resource(R.string.common_unexpected_error), failureDetail(result))
    }

    @Test
    fun `a network error shows the no connection text`() {
        assertEquals(UiText.Resource(R.string.network_error), failureDetail(ApiResult.NetworkError))
    }

    @Test
    fun `a room still in use shows only its fixed text`() {
        val result = ApiResult.ServerError("ROOM_IN_USE", "Pokój jest używany", emptyList())

        assertEquals(UserMessage(UiText.Resource(R.string.room_delete_in_use)), roomDeleteFailureMessage(summary, result))
    }

    @Test
    fun `any other room delete failure uses the shared text`() {
        val result = ApiResult.ServerError("ROOM_NOT_FOUND", "Nie znaleziono pokoju", emptyList())

        assertEquals(UserMessage(summary, UiText.Raw("Nie znaleziono pokoju")), roomDeleteFailureMessage(summary, result))
    }
}

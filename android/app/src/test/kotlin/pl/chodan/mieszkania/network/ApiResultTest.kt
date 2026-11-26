package pl.chodan.mieszkania.network

import org.junit.Assert.assertEquals
import org.junit.Test

class ApiResultTest {

    @Test
    fun `map transforms a success`() {
        assertEquals(ApiResult.Success(3), ApiResult.Success("abc").map { it.length })
    }

    @Test
    fun `map keeps every failure as it is`() {
        val failures = listOf(
            ApiResult.ServerError("VALIDATION_FAILED", "x", listOf("name: y")),
            ApiResult.SessionExpired,
            ApiResult.NetworkError,
        )

        failures.forEach { failure ->
            assertEquals(failure, (failure as ApiResult<String>).map { it.length })
        }
    }
}

package pl.chodan.mieszkania.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.get
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Test
import pl.chodan.mieszkania.api.infrastructure.wrap
import java.io.IOException
import java.net.SocketTimeoutException

class ApiCallTest {

    @Test
    fun `a 401 is a session expiry`() {
        assertEquals(ApiResult.SessionExpired, failureResult(401, """{"code":"UNAUTHORIZED","message":"x","details":[]}"""))
    }

    @Test
    fun `a 4xx with an ApiError body gives its message`() {
        val body = """{"code":"VALIDATION_FAILED","message":"Nazwa jest wymagana","details":["name"]}"""

        assertEquals(ApiResult.ServerError("Nazwa jest wymagana"), failureResult(400, body))
    }

    @Test
    fun `an ApiError with an unknown code and no details still decodes`() {
        val body = """{"code":"SOMETHING_NEW","message":"Nie znaleziono","extra":1}"""

        assertEquals(ApiResult.ServerError("Nie znaleziono"), failureResult(404, body))
    }

    @Test
    fun `an unreadable or empty body gives a server error without a message`() {
        assertEquals(ApiResult.ServerError(null), failureResult(500, "<html>Bad gateway</html>"))
        assertEquals(ApiResult.ServerError(null), failureResult(502, ""))
        assertEquals(ApiResult.ServerError(null), failureResult(503, null))
    }

    @Test
    fun `a successful response gives its body`() = runTest {
        val client = HttpClient(MockEngine { respond("ok") })

        val result = apiCall<String> { client.get("http://localhost/").wrap() }

        assertEquals(ApiResult.Success("ok"), result)
    }

    @Test
    fun `an IOException is a network error`() = runTest {
        val result = apiCall<String> { throw IOException("Connection refused") }

        assertEquals(ApiResult.NetworkError, result)
    }

    @Test
    fun `a request timeout is a network error`() = runTest {
        val result = apiCall<String> { throw HttpRequestTimeoutException("http://localhost/", 10_000) }

        assertEquals(ApiResult.NetworkError, result)
    }

    @Test
    fun `a socket read timeout is a network error`() = runTest {
        val result = apiCall<String> { throw SocketTimeoutException("Read timed out") }

        assertEquals(ApiResult.NetworkError, result)
    }

    @Test
    fun `an undecodable success body is a server error without a message`() = runTest {
        val result = apiCall<String> { throw SerializationException("Unexpected JSON token") }

        assertEquals(ApiResult.ServerError(null), result)
    }

    @Test(expected = CancellationException::class)
    fun `a cancellation is rethrown`() = runTest {
        apiCall<String> { throw CancellationException("cancelled") }
    }
}

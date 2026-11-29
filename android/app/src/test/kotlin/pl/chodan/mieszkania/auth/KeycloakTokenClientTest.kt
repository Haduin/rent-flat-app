package pl.chodan.mieszkania.auth

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import java.net.URLDecoder
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.chodan.mieszkania.BuildConfig

class KeycloakTokenClientTest {

    private val requests = mutableListOf<HttpRequestData>()

    private fun client(status: HttpStatusCode, body: String) = KeycloakTokenClient(
        MockEngine { request ->
            requests += request
            respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
        },
    )

    private fun HttpRequestData.form(): Map<String, String> =
        String((body as OutgoingContent.ByteArrayContent).bytes()).split("&").associate { pair ->
            val (name, value) = pair.split("=").map { URLDecoder.decode(it, Charsets.UTF_8) }
            name to value
        }

    @Test
    fun `password grant posts the form and computes the expiry`() = runTest {
        val before = System.currentTimeMillis() / 1000
        val result = client(
            HttpStatusCode.OK,
            """{"access_token":"a","refresh_token":"r","expires_in":300,"token_type":"Bearer"}""",
        ).passwordGrant("myuser", "pa ss&word")

        val tokens = (result as TokenResult.Success).tokens
        assertEquals("a", tokens.accessToken)
        assertEquals("r", tokens.refreshToken)
        assertTrue(tokens.expiresAtEpochSeconds in before + 300..before + 301)
        val request = requests.single()
        assertEquals("${BuildConfig.OIDC_ISSUER}/protocol/openid-connect/token", request.url.toString())
        val form = request.form()
        assertEquals("password", form["grant_type"])
        assertEquals("mieszkanie_android", form["client_id"])
        assertEquals("myuser", form["username"])
        assertEquals("pa ss&word", form["password"])
        assertEquals("openid profile email offline_access", form["scope"])
    }

    @Test
    fun `a rejected grant carries the status and the oauth error`() = runTest {
        val result = client(
            HttpStatusCode.BadRequest,
            """{"error":"invalid_grant","error_description":"Invalid user credentials"}""",
        ).passwordGrant("myuser", "wrong")

        assertEquals(TokenResult.Rejected(400, "invalid_grant"), result)
    }

    @Test
    fun `a non-json error body is rejected without an oauth error`() = runTest {
        val result = client(HttpStatusCode.BadGateway, "<html>Bad gateway</html>").refreshGrant("r")

        assertEquals(TokenResult.Rejected(502, null), result)
        assertEquals("refresh_token", requests.single().form()["grant_type"])
    }

    @Test
    fun `an undecodable token response fails without quoting the tokens`() = runTest {
        val client = client(HttpStatusCode.OK, """{"access_token":"secret-access","refresh_token":"secret-refresh"}""")

        val failure = runCatching { client.refreshGrant("r") }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals(false, failure.toString().contains("secret"))
        assertEquals(null, failure?.cause)
    }

    @Test
    fun `logout posts the refresh token`() = runTest {
        val status = client(HttpStatusCode.NoContent, "").logout("r")

        assertEquals(204, status)
        val request = requests.single()
        assertEquals("${BuildConfig.OIDC_ISSUER}/protocol/openid-connect/logout", request.url.toString())
        assertEquals("r", request.form()["refresh_token"])
        assertEquals("mieszkanie_android", request.form()["client_id"])
    }

    @Test
    fun `tokens never print their values`() {
        val text = AuthTokens(accessToken = "secret-access", refreshToken = "secret-refresh", expiresAtEpochSeconds = 42).toString()

        assertEquals("AuthTokens(expiresAtEpochSeconds=42)", text)
    }
}

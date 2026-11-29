package pl.chodan.model.notifications.routing

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import io.mockk.coVerify
import io.mockk.confirmVerified
import io.mockk.mockk
import kotlinx.serialization.json.Json
import org.koin.dsl.module
import pl.chodan.error.ApiError
import pl.chodan.error.ErrorCode
import pl.chodan.model.notifications.dto.DevicePlatform
import pl.chodan.model.notifications.service.DeviceService
import pl.chodan.testutil.installTestAuthentication
import pl.chodan.testutil.installTestContentNegotiation
import pl.chodan.testutil.installTestErrorHandling
import pl.chodan.testutil.startTestKoin
import pl.chodan.testutil.stopTestKoin
import pl.chodan.testutil.testAuthHeader
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DeviceRoutingTest {

    private val deviceService = mockk<DeviceService>(relaxUnitFun = true)

    private fun ApplicationTestBuilder.setup() {
        startTestKoin(module { single { deviceService } })
        application {
            installTestContentNegotiation()
            installTestErrorHandling()
            installTestAuthentication()
            configureDeviceRouting()
        }
    }

    private fun HttpRequestBuilder.jsonBody(body: String) {
        testAuthHeader()
        contentType(ContentType.Application.Json)
        setBody(body)
    }

    @AfterTest
    fun tearDown() {
        stopTestKoin()
    }

    @Test
    fun `POST devices registers the token for the authenticated subject`() = testApplication {
        setup()

        val response = client.post("/devices") { jsonBody("""{"token":"fcm-token","platform":"ANDROID"}""") }

        assertEquals(HttpStatusCode.NoContent, response.status)
        coVerify(exactly = 1) { deviceService.register("test-sub", "fcm-token", DevicePlatform.ANDROID) }
    }

    @Test
    fun `DELETE devices unregisters the token for the authenticated subject`() = testApplication {
        setup()

        val response = client.delete("/devices") { jsonBody("""{"token":"fcm-token"}""") }

        assertEquals(HttpStatusCode.NoContent, response.status)
        coVerify(exactly = 1) { deviceService.unregister("test-sub", "fcm-token") }
    }

    @Test
    fun `devices endpoints reject a blank, too long, control-character or non-ASCII token`() = testApplication {
        setup()
        // Tab, newline, U+0001 and DEL are written as JSON escapes, so they reach the validation decoded.
        val controlCharacters = listOf("fcm\\ttoken", "fcm\\ntoken", "fcm\\u0001token", "fcm\\u007ftoken")
        // The last one is within the character limit, but not within the byte limit of the unique index.
        val tokens = listOf("   ", "a".repeat(2049), "fcm token", "żeton", "€".repeat(2048)) + controlCharacters
        val cases = tokens.flatMap { token ->
            listOf(
                HttpMethod.Post to """{"token":"$token","platform":"ANDROID"}""",
                HttpMethod.Delete to """{"token":"$token"}""",
            )
        }

        for ((method, body) in cases) {
            val response = client.request("/devices") {
                this.method = method
                jsonBody(body)
            }
            val case = "$method ${body.take(40)}"
            assertEquals(HttpStatusCode.BadRequest, response.status, case)
            assertEquals(ErrorCode.VALIDATION_FAILED, Json.decodeFromString<ApiError>(response.bodyAsText()).code, case)
        }
        confirmVerified(deviceService)
    }

    @Test
    fun `devices endpoints accept a token of the maximum length`() = testApplication {
        setup()
        val token = "a".repeat(2048)

        val registered = client.post("/devices") { jsonBody("""{"token":"$token","platform":"ANDROID"}""") }
        val unregistered = client.delete("/devices") { jsonBody("""{"token":"$token"}""") }

        assertEquals(HttpStatusCode.NoContent, registered.status)
        assertEquals(HttpStatusCode.NoContent, unregistered.status)
        coVerify(exactly = 1) { deviceService.register("test-sub", token, DevicePlatform.ANDROID) }
        coVerify(exactly = 1) { deviceService.unregister("test-sub", token) }
    }

    @Test
    fun `devices endpoints accept an FCM-shaped token and the ends of the allowed range`() = testApplication {
        setup()

        for (token in listOf("cX1-ab_9QzE:APA91bH-x_Yz0", "!token~")) {
            val registered = client.post("/devices") { jsonBody("""{"token":"$token","platform":"ANDROID"}""") }
            val unregistered = client.delete("/devices") { jsonBody("""{"token":"$token"}""") }

            assertEquals(HttpStatusCode.NoContent, registered.status, token)
            assertEquals(HttpStatusCode.NoContent, unregistered.status, token)
            coVerify(exactly = 1) { deviceService.register("test-sub", token, DevicePlatform.ANDROID) }
            coVerify(exactly = 1) { deviceService.unregister("test-sub", token) }
        }
    }

    @Test
    fun `POST devices rejects an unknown platform`() = testApplication {
        setup()

        val response = client.post("/devices") { jsonBody("""{"token":"fcm-token","platform":"IOS"}""") }

        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertEquals(ErrorCode.INVALID_PAYLOAD, Json.decodeFromString<ApiError>(response.bodyAsText()).code)
        confirmVerified(deviceService)
    }
}

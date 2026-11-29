package pl.chodan.mieszkania.network

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.chodan.mieszkania.api.apis.ContractsApi
import pl.chodan.mieszkania.api.apis.DevicesApi
import pl.chodan.mieszkania.api.infrastructure.wrap
import pl.chodan.mieszkania.api.models.DeleteContractDTO
import pl.chodan.mieszkania.auth.FakeAuthRepository
import pl.chodan.mieszkania.push.PushModule

class ApiHttpClientTest {

    private val requests = mutableListOf<HttpRequestData>()
    private val authRepository = FakeAuthRepository()

    private suspend fun call(vararg statuses: HttpStatusCode, afterFirstRequest: () -> Unit = {}): ApiResult<String> {
        val queue = ArrayDeque(statuses.toList())
        val client = apiHttpClient(
            MockEngine { request ->
                requests += request
                if (1 == requests.size) afterFirstRequest()
                respond("ok", queue.removeFirst())
            },
            authRepository,
        )
        return apiCall<String> { client.get("http://localhost/apartments").wrap() }
    }

    @Test
    fun `without a session the request is not sent and the result is an expired session`() = runTest {
        authRepository.accessTokenResult = null

        assertEquals(ApiResult.SessionExpired, call())
        assertTrue(requests.isEmpty())
    }

    @Test
    fun `the access token is sent as a bearer token`() = runTest {
        assertEquals(ApiResult.Success("ok"), call(HttpStatusCode.OK))

        assertEquals("Bearer access-token", requests.single().headers[HttpHeaders.Authorization])
    }

    @Test
    fun `a 401 refreshes with the token the rejected request carried and retries once`() = runTest {
        authRepository.accessTokenResult = "old-token"

        val result = call(HttpStatusCode.Unauthorized, HttpStatusCode.OK) { authRepository.accessTokenResult = "new-token" }

        assertEquals(ApiResult.Success("ok"), result)
        assertEquals(listOf<String?>("old-token"), authRepository.refreshCalls)
        assertEquals(2, requests.size)
    }

    @Test
    fun `deleting a contract sends DELETE with the termination details as a JSON body`() = runTest {
        val client = apiHttpClient(
            MockEngine { request ->
                requests += request
                respond("", HttpStatusCode.NoContent)
            },
            authRepository,
        )
        val dto = DeleteContractDTO(
            contractId = 7,
            terminationDate = "2026-11-30",
            depositReturned = true,
            positiveCancel = false,
            description = "Wyprowadzka",
        )

        val result = apiCall { ContractsApi("http://localhost", client).deleteContract(dto) }

        assertEquals(ApiResult.Success(Unit), result)
        val request = requests.single()
        assertEquals(HttpMethod.Delete, request.method)
        assertEquals("/contracts", request.url.encodedPath)
        assertEquals(
            Json.parseToJsonElement(
                """{"contractId":7,"terminationDate":"2026-11-30","depositReturned":true,"positiveCancel":false,"description":"Wyprowadzka"}""",
            ),
            Json.parseToJsonElement(request.body.toByteArray().decodeToString()),
        )
    }

    @Test
    fun `registering and unregistering a device send POST and DELETE with a JSON body`() = runTest {
        val client = apiHttpClient(
            MockEngine { request ->
                requests += request
                respond("", HttpStatusCode.NoContent)
            },
            authRepository,
        )
        val api = DevicesApi("http://localhost", client)

        assertEquals(ApiResult.Success(Unit), PushModule.provideRegisterDeviceToken(api)("fcm-token"))
        assertEquals(ApiResult.Success(Unit), PushModule.provideUnregisterDeviceToken(api)("fcm-token"))

        assertEquals(listOf(HttpMethod.Post, HttpMethod.Delete), requests.map { it.method })
        assertEquals(listOf("/devices", "/devices"), requests.map { it.url.encodedPath })
        assertEquals(
            listOf("""{"token":"fcm-token","platform":"ANDROID"}""", """{"token":"fcm-token"}""")
                .map { Json.parseToJsonElement(it) },
            requests.map { Json.parseToJsonElement(it.body.toByteArray().decodeToString()) },
        )
    }
}

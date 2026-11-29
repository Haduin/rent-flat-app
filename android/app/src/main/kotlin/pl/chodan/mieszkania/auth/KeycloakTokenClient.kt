package pl.chodan.mieszkania.auth

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.forms.submitForm
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Parameters
import io.ktor.http.isSuccess
import io.ktor.http.parameters
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import pl.chodan.mieszkania.BuildConfig
import pl.chodan.mieszkania.network.apiJson
import pl.chodan.mieszkania.network.installTimeouts

@Serializable
data class AuthTokens(
    val accessToken: String,
    val refreshToken: String?,
    val expiresAtEpochSeconds: Long,
) {
    // The tokens are credentials, so a log line or an error message showing this object must not carry them.
    override fun toString() = "AuthTokens(expiresAtEpochSeconds=$expiresAtEpochSeconds)"
}

sealed interface TokenResult {
    data class Success(val tokens: AuthTokens) : TokenResult
    data class Rejected(val status: Int, val error: String?) : TokenResult
}

/** Talks to Keycloak's OIDC endpoints with its own client: the API client's bearer plugin must not wrap these calls. */
@Singleton
class KeycloakTokenClient(engine: HttpClientEngine) {

    @Inject
    constructor() : this(OkHttp.create())

    private val httpClient = HttpClient(engine) {
        expectSuccess = false
        installTimeouts()
    }
    private val endpoint = "${BuildConfig.OIDC_ISSUER}/protocol/openid-connect"

    suspend fun passwordGrant(username: String, password: String): TokenResult = requestTokens(
        parameters {
            append("grant_type", "password")
            append("client_id", BuildConfig.OIDC_CLIENT_ID)
            append("username", username)
            append("password", password)
            append("scope", SCOPE)
        },
    )

    suspend fun refreshGrant(refreshToken: String): TokenResult = requestTokens(
        parameters {
            append("grant_type", "refresh_token")
            append("client_id", BuildConfig.OIDC_CLIENT_ID)
            append("refresh_token", refreshToken)
        },
    )

    /** Returns the HTTP status; the caller decides how much a failed server-side logout matters. */
    suspend fun logout(refreshToken: String): Int = httpClient.submitForm(
        url = "$endpoint/logout",
        formParameters = parameters {
            append("client_id", BuildConfig.OIDC_CLIENT_ID)
            append("refresh_token", refreshToken)
        },
    ).status.value

    private suspend fun requestTokens(form: Parameters): TokenResult {
        val requestedAtEpochSeconds = System.currentTimeMillis() / 1000
        val response = httpClient.submitForm(url = "$endpoint/token", formParameters = form)
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            val error = runCatching { apiJson.decodeFromString<OAuthError>(body).error }.getOrNull()
            return TokenResult.Rejected(response.status.value, error)
        }
        // The decoder's message quotes the input, so the token JSON must not travel on with the exception.
        val tokens = try {
            apiJson.decodeFromString<TokenResponse>(body)
        } catch (e: SerializationException) {
            throw IllegalStateException("Token response could not be decoded")
        }
        return TokenResult.Success(
            AuthTokens(
                accessToken = tokens.accessToken,
                refreshToken = tokens.refreshToken,
                expiresAtEpochSeconds = requestedAtEpochSeconds + tokens.expiresIn,
            ),
        )
    }

    @Serializable
    private class TokenResponse(
        @SerialName("access_token") val accessToken: String,
        @SerialName("refresh_token") val refreshToken: String? = null,
        @SerialName("expires_in") val expiresIn: Long,
    )

    @Serializable
    private class OAuthError(val error: String? = null)

    private companion object {
        // offline_access keeps the session past the realm's SSO idle timeout, so pushes can still be shown.
        // A refresh keeps the granted scope, so only the password grant sends it.
        const val SCOPE = "openid profile email offline_access"
    }
}

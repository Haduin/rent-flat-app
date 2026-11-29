package pl.chodan.mieszkania.network

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.logging.ANDROID
import io.ktor.client.statement.request
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import pl.chodan.mieszkania.BuildConfig
import pl.chodan.mieszkania.api.apis.ApartmentsApi
import pl.chodan.mieszkania.api.apis.ContractsApi
import pl.chodan.mieszkania.api.apis.DevicesApi
import pl.chodan.mieszkania.api.apis.ExpenseTemplatesApi
import pl.chodan.mieszkania.api.apis.ExpensesApi
import pl.chodan.mieszkania.api.apis.PaymentsApi
import pl.chodan.mieszkania.api.apis.PersonsApi
import pl.chodan.mieszkania.api.apis.RoomsApi
import pl.chodan.mieszkania.api.apis.StatisticsApi
import pl.chodan.mieszkania.auth.AuthRepository
import javax.inject.Singleton

// Nulls are sent explicitly: the backend's nullable DTO fields have no defaults, so an omitted key is rejected.
internal val apiJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

internal fun HttpClientConfig<*>.installTimeouts() {
    install(HttpTimeout) {
        connectTimeoutMillis = 10_000
        requestTimeoutMillis = 15_000
    }
}

/** A missing token ends the call before it is sent; [apiCall] reports it as an expired session. */
fun apiHttpClient(engine: HttpClientEngine, authRepository: AuthRepository): HttpClient = HttpClient(engine) {
    expectSuccess = false
    installTimeouts()
    install(ContentNegotiation) {
        json(apiJson)
    }
    install(Auth) {
        bearer {
            cacheTokens = false
            loadTokens { BearerTokens(authRepository.accessToken() ?: throw NoSessionException(), null) }
            // Without token caching oldTokens is a fresh load, so the rejected token is read from the failed request.
            refreshTokens {
                val rejectedAccessToken = response.request.headers[HttpHeaders.Authorization]?.removePrefix("Bearer ")
                authRepository.refreshAccessToken(rejectedAccessToken)?.let { BearerTokens(it, null) }
            }
        }
    }
    if (BuildConfig.DEBUG) {
        install(Logging) {
            logger = Logger.ANDROID
            level = LogLevel.HEADERS
            sanitizeHeader { HttpHeaders.Authorization == it }
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideHttpClient(authRepository: AuthRepository): HttpClient = apiHttpClient(OkHttp.create(), authRepository)

    @Provides
    @Singleton
    fun provideApartmentsApi(httpClient: HttpClient): ApartmentsApi =
        ApartmentsApi(BuildConfig.API_BASE_URL, httpClient)

    @Provides
    @Singleton
    fun provideContractsApi(httpClient: HttpClient): ContractsApi =
        ContractsApi(BuildConfig.API_BASE_URL, httpClient)

    @Provides
    @Singleton
    fun provideDevicesApi(httpClient: HttpClient): DevicesApi =
        DevicesApi(BuildConfig.API_BASE_URL, httpClient)

    @Provides
    @Singleton
    fun provideExpensesApi(httpClient: HttpClient): ExpensesApi =
        ExpensesApi(BuildConfig.API_BASE_URL, httpClient)

    @Provides
    @Singleton
    fun provideExpenseTemplatesApi(httpClient: HttpClient): ExpenseTemplatesApi =
        ExpenseTemplatesApi(BuildConfig.API_BASE_URL, httpClient)

    @Provides
    @Singleton
    fun providePaymentsApi(httpClient: HttpClient): PaymentsApi =
        PaymentsApi(BuildConfig.API_BASE_URL, httpClient)

    @Provides
    @Singleton
    fun providePersonsApi(httpClient: HttpClient): PersonsApi =
        PersonsApi(BuildConfig.API_BASE_URL, httpClient)

    @Provides
    @Singleton
    fun provideRoomsApi(httpClient: HttpClient): RoomsApi =
        RoomsApi(BuildConfig.API_BASE_URL, httpClient)

    @Provides
    @Singleton
    fun provideStatisticsApi(httpClient: HttpClient): StatisticsApi =
        StatisticsApi(BuildConfig.API_BASE_URL, httpClient)
}

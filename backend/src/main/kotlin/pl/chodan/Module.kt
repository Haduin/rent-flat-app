@file:OptIn(ExperimentalSerializationApi::class)

package pl.chodan

import com.auth0.jwk.JwkProviderBuilder
import io.github.smiley4.ktoropenapi.OpenApi
import io.github.smiley4.ktoropenapi.config.ExampleEncoder
import io.github.smiley4.ktoropenapi.config.OutputFormat
import io.github.smiley4.ktoropenapi.config.SchemaGenerator
import io.github.smiley4.ktoropenapi.openApi
import io.github.smiley4.schemakenerator.swagger.data.RefType
import io.github.smiley4.schemakenerator.swagger.data.TitleType
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.plugins.calllogging.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import org.koin.core.module.Module
import org.koin.ktor.ext.inject
import org.slf4j.LoggerFactory
import org.slf4j.event.Level
import pl.chodan.config.Config
import pl.chodan.context.KtorUserDetailsPrincipal
import pl.chodan.context.UserDetails
import pl.chodan.error.ApiError
import pl.chodan.error.ErrorCode
import java.net.URL

fun Application.configureModules() {

    val config by inject<Config>()
    val logger = LoggerFactory.getLogger(Module::class.java)
    install(Authentication) {
        jwt("auth-jwt") {
            verifier(
                JwkProviderBuilder(URL("${config.keycloak.url}/realms/${config.keycloak.realm}/protocol/openid-connect/certs")).build(),
                issuer = "${config.keycloak.url}/realms/${config.keycloak.realm}",
            ) {
                // Tolerancja różnicy zegarów między Keycloak a backendem (iat/exp/nbf).
                // Bez niej świeżo wydany token bywa odrzucany (401), gdy zegar Keycloak się spieszy.
                acceptLeeway(5)
            }
            validate { credential ->
                try {
                    val subject: String? = credential.payload.subject
                    val username = credential.payload.getClaim("preferred_username").asString()
                    val email = credential.payload.getClaim("email")?.asString()
                    val roles = credential.payload.getClaim("realm_access")?.asMap()?.get("roles") as? List<String>
                        ?: emptyList()

                    if (null != subject && null != username) {
                        val userDetails = UserDetails(
                            subject = subject, username = username, email = email, roles = roles, isAuthenticated = true
                        )
                        KtorUserDetailsPrincipal(userDetails)
                    } else {
                        logger.warn("Brak sub lub preferred_username w tokenie JWT dla '$subject'")
                        null
                    }
                } catch (e: Exception) {
                    logger.error(
                        "Błąd walidacji tokenu JWT: ${e.message}", e
                    )
                    null
                }
            }

            challenge { _, _ ->
                call.respond(HttpStatusCode.Unauthorized, ApiError(ErrorCode.UNAUTHORIZED, "Brak ważnego tokenu"))
            }
        }
    }

    install(CORS) {
        allowHeader(HttpHeaders.Authorization)
        allowHeader(HttpHeaders.ContentType)
        allowHeader(HttpHeaders.AccessControlAllowOrigin)
        allowHeader(HttpHeaders.AccessControlAllowHeaders)

        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
        allowMethod(HttpMethod.Options)

        allowNonSimpleContentTypes = true
        allowCredentials = true
        allowSameOrigin = true

        config.ktor.cors.allowedHosts.forEach { allowHost(it) }


    }
    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true
        })
    }
    install(CallLogging) {
        level = Level.INFO
    }
}

fun Application.configureOpenAPI() {
    install(OpenApi) {
        info {
            title = "Rental API"
            version = "1.0.0"
            description = "API for rental management"

        }
        outputFormat = OutputFormat.JSON
        schemas {
            generator = SchemaGenerator.kotlinx {
                title = TitleType.SIMPLE
                referencePath = RefType.OPENAPI_SIMPLE
            }
        }
        examples {
            exampleEncoder = ExampleEncoder.jackson()
        }
        security {
            defaultUnauthorizedResponse {
                description = "UNAUTHORIZED"
                body<ApiError>()
            }
        }
    }
    routing {
        route("openapi.json") {
            openApi()
        }
    }
}
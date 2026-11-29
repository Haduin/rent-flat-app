package pl.chodan.model.notifications.dto

import io.ktor.server.plugins.requestvalidation.*

private const val MAX_TOKEN_LENGTH = 2048

// ASCII only, so that the length limit also bounds the bytes the unique index has to hold.
private val TOKEN_CHARACTERS = '!'..'~'

fun RequestValidationConfig.notificationsValidation() {
    validate<RegisterDeviceRequest> { validateToken(it.token) }
    validate<UnregisterDeviceRequest> { validateToken(it.token) }
}

private fun validateToken(token: String) = when {
    token.isBlank() -> ValidationResult.Invalid("token: token urządzenia jest wymagany")
    token.length > MAX_TOKEN_LENGTH ->
        ValidationResult.Invalid("token: token urządzenia może mieć najwyżej $MAX_TOKEN_LENGTH znaków")

    token.any { it !in TOKEN_CHARACTERS } ->
        ValidationResult.Invalid("token: token urządzenia może zawierać tylko znaki ASCII bez spacji")

    else -> ValidationResult.Valid
}

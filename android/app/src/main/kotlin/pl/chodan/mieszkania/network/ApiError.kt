package pl.chodan.mieszkania.network

import kotlinx.serialization.Serializable

/** Lenient twin of the backend's `ApiError`: `code` stays a String, so a code the generated enum does not know still decodes. */
@Serializable
data class ApiError(
    val code: String,
    val message: String,
    val details: List<String> = emptyList(),
)

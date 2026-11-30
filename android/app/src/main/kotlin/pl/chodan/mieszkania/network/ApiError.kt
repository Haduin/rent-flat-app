package pl.chodan.mieszkania.network

import kotlinx.serialization.Serializable

/** Lenient twin of the backend's `ApiError`: `code` stays a String, so a code the generated enum does not know still decodes, and a missing field never fails the decode. */
@Serializable
data class ApiError(
    val code: String? = null,
    val message: String? = null,
    val details: List<String> = emptyList(),
)

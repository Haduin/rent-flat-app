package pl.chodan.model.notifications.dto

import kotlinx.serialization.Serializable

@Serializable
data class RegisterDeviceRequest(val token: String, val platform: DevicePlatform)

@Serializable
data class UnregisterDeviceRequest(val token: String)

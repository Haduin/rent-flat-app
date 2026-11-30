package pl.chodan.model.notifications.service

interface PushSender {
    /** Sends [data] to every token and returns the tokens that are no longer valid. */
    suspend fun send(tokens: List<String>, data: Map<String, String>): List<String>
}

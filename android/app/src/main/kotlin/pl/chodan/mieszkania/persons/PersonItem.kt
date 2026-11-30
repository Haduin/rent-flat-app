package pl.chodan.mieszkania.persons

private const val RESIDENT_STATUS = "RESIDENT"

/** UI model of one person; [status] is the backend value, kept so an edit can send it back unchanged. */
data class PersonItem(
    val id: Int,
    val firstName: String,
    val lastName: String,
    val documentNumber: String?,
    val nationality: String?,
    val status: String,
) {
    val fullName: String get() = "$firstName $lastName"

    val isResident: Boolean get() = RESIDENT_STATUS == status
}

/** The four person form values, trimmed, as both requests send them. */
data class PersonValues(
    val firstName: String,
    val lastName: String,
    val documentNumber: String,
    val nationality: String,
)

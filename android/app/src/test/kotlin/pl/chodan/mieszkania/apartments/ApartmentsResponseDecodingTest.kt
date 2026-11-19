package pl.chodan.mieszkania.apartments

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.chodan.mieszkania.api.models.ApartmentWithRooms

class ApartmentsResponseDecodingTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private fun decode(body: String): List<ApartmentWithRooms> = json.decodeFromString(body)

    @Test
    fun `apartments with nested rooms decode keeping names and room order`() {
        val body = checkNotNull(javaClass.getResource("/apartments-response.json")).readText()

        val apartments = decode(body)

        assertEquals(listOf("Chmielna", "Miedzynarodowa"), apartments.map { it.apartmentName })
        assertEquals(
            listOf("Pok 1-1", "Pok 2", "Pok 3", "Pok 4"),
            apartments[1].rooms.map { it.roomName },
        )
    }

    @Test
    fun `a room with null apartmentId and an apartment without rooms decode`() {
        val body = """
            [
              {"apartmentId": 1, "apartmentName": "A", "rooms": [{"roomId": 7, "roomName": "R", "apartmentId": null}]},
              {"apartmentId": 2, "apartmentName": "B", "rooms": []}
            ]
        """.trimIndent()

        val apartments = decode(body)

        assertNull(apartments[0].rooms.single().apartmentId)
        assertTrue(apartments[1].rooms.isEmpty())
    }
}

package pl.chodan.mieszkania.apartments

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.chodan.mieszkania.api.models.ApartmentWithRooms
import pl.chodan.mieszkania.api.models.RoomDetails

class ApartmentsMapperTest {

    private fun apartment(id: Int, name: String, vararg roomNames: String) = ApartmentWithRooms(
        apartmentId = id,
        apartmentName = name,
        rooms = roomNames.mapIndexed { index, roomName -> RoomDetails(roomId = index, roomName = roomName, apartmentId = id) },
    )

    @Test
    fun `apartment id, name and room names are kept in order`() {
        val item = apartment(2, "Miedzynarodowa", "Pok 1-1", "Pok 2", "Pok 3").toApartmentItem()

        assertEquals(ApartmentItem(id = 2, name = "Miedzynarodowa", rooms = listOf("Pok 1-1", "Pok 2", "Pok 3")), item)
    }

    @Test
    fun `an apartment with no rooms maps to an empty room list`() {
        assertEquals(emptyList<String>(), apartment(3, "Pusta").toApartmentItem().rooms)
    }

    @Test
    fun `a room with null apartmentId is tolerated`() {
        val source = ApartmentWithRooms(
            apartmentId = 4,
            apartmentName = "Chmielna",
            rooms = listOf(RoomDetails(roomId = 7, roomName = "Pok 7", apartmentId = null)),
        )

        assertEquals(ApartmentItem(id = 4, name = "Chmielna", rooms = listOf("Pok 7")), source.toApartmentItem())
    }
}

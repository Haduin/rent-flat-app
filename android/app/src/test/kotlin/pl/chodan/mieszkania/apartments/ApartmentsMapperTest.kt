package pl.chodan.mieszkania.apartments

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.chodan.mieszkania.api.models.ApartmentWithRooms
import pl.chodan.mieszkania.api.models.ContractDTO
import pl.chodan.mieszkania.ui.components.BadgeTone

class ApartmentsMapperTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private inline fun <reified T> fixture(name: String): T =
        json.decodeFromString(checkNotNull(javaClass.getResource(name)).readText())

    private val items = toApartmentItems(
        apartments = fixture<List<ApartmentWithRooms>>("/apartments-response.json"),
        contracts = fixture<List<ContractDTO>>("/contracts-response.json"),
    )

    private fun apartment(id: Int) = items.single { id == it.id }

    @Test
    fun `only active contracts with a room occupy a room`() {
        val chmielna = apartment(1)

        assertEquals(listOf(1, 2), chmielna.rooms.filter { null != it.occupant }.map { it.id })
        assertNull(chmielna.rooms.single { 3 == it.id }.occupant)
    }

    @Test
    fun `the tenant name is first and last name trimmed, with the contract rent`() {
        val rooms = apartment(1).rooms

        assertEquals(RoomOccupant(tenantName = "Jan Kowalski", rent = 1500.0), rooms.single { 1 == it.id }.occupant)
        assertEquals(RoomOccupant(tenantName = "Anna", rent = null), rooms.single { 2 == it.id }.occupant)
    }

    @Test
    fun `occupied count and total rent are per apartment and keep the room order`() {
        assertEquals(2, apartment(1).occupiedCount)
        assertEquals(1500.0, apartment(1).totalRent, 0.0)
        assertEquals(1, apartment(2).occupiedCount)
        assertEquals(2000.0, apartment(2).totalRent, 0.0)
        assertEquals(listOf("Pok 1-1", "Pok 2", "Pok 3", "Pok 4"), apartment(2).rooms.map { it.name })
    }

    @Test
    fun `the badge tone is neutral without rooms, success from 70 percent, otherwise warning`() {
        assertEquals(BadgeTone.Neutral, occupancyTone(occupied = 0, rooms = 0))
        assertEquals(BadgeTone.Success, occupancyTone(occupied = 7, rooms = 10))
        assertEquals(BadgeTone.Warning, occupancyTone(occupied = 2, rooms = 3))
        assertEquals(BadgeTone.Warning, occupancyTone(occupied = 0, rooms = 4))
    }
}

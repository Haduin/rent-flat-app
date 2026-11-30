package pl.chodan.mieszkania.expenses

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.state.UiText

class CostScopeTest {

    private val mokotow = ScopeApartment(1, "Mokotów", listOf(ScopeRoom(3, "Pokój 1"), ScopeRoom(4, "Pokój 2")))
    private val wola = ScopeApartment(2, "Wola", listOf(ScopeRoom(7, "Pokój A")))
    private val apartments = listOf(mokotow, wola)

    private val chooseApartment = UiText.Resource(R.string.cost_scope_apartment_required)
    private val chooseRoom = UiText.Resource(R.string.cost_scope_room_required)

    @Test
    fun `a scope other than general needs an apartment and the room scope needs a room`() {
        assertNull(costScopeApartmentError(CostScope.General, null))
        assertEquals(chooseApartment, costScopeApartmentError(CostScope.Property, null))
        assertEquals(chooseApartment, costScopeApartmentError(CostScope.Room, null))
        assertNull(costScopeApartmentError(CostScope.Property, 1))
        assertNull(costScopeRoomError(CostScope.Property, null))
        assertEquals(chooseRoom, costScopeRoomError(CostScope.Room, null))
        assertNull(costScopeRoomError(CostScope.Room, 3))
    }

    @Test
    fun `the ids drop what a narrower scope left selected`() {
        assertEquals(CostScopeIds(null, null), costScopeIds(CostScope.General, 1, 3))
        assertEquals(CostScopeIds(1, null), costScopeIds(CostScope.Property, 1, 3))
        assertEquals(CostScopeIds(1, 3), costScopeIds(CostScope.Room, 1, 3))
    }

    @Test
    fun `the prefill is room when a room is set, else apartment, else general`() {
        assertEquals(CostScope.Room, prefillCostScope(1, 3))
        assertEquals(CostScope.Property, prefillCostScope(1, null))
        assertEquals(CostScope.General, prefillCostScope(null, null))
        assertEquals(CostScope.Room, costScopeState(1, 3).scope)
    }

    @Test
    fun `changing the apartment clears a room that is not in it and keeps one that is`() {
        val withRoom = costScopeState(1, 3).withApartments(apartments)

        assertNull(withRoom.selectApartment(2).room.value)
        assertEquals(3, withRoom.selectApartment(1).room.value)
        assertEquals(listOf(ScopeRoom(7, "Pokój A")), withRoom.selectApartment(2).roomOptions)
    }

    @Test
    fun `a submit shows the scope errors and only a valid scope is valid`() {
        val submitted = costScopeState().selectScope(CostScope.Room).submit()

        assertFalse(submitted.isValid)
        assertEquals(chooseApartment, submitted.apartment.visibleError)
        assertEquals(chooseRoom, submitted.room.visibleError)
        assertTrue(submitted.withApartments(apartments).selectApartment(1).selectRoom(4).isValid)
        assertTrue(costScopeState().submit().isValid)
    }
}

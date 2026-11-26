package pl.chodan.mieszkania.shell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TabsStateTest {

    @Test
    fun `every stack starts at its root and the more tab starts at the apartments list`() {
        val state = TabsState()

        assertEquals(Tab.Dashboard, state.selectedTab)
        assertTrue(Tab.entries.all { state.stack(it).isNotEmpty() })
        assertEquals(listOf(DashboardRoot), state.stack(Tab.Dashboard))
        assertEquals(listOf(PaymentsRoot), state.stack(Tab.Payments))
        assertEquals(listOf(ExpensesRoot), state.stack(Tab.Expenses))
        assertEquals(listOf(ContractsRoot), state.stack(Tab.Contracts))
        assertEquals(listOf(ApartmentsRoot), state.stack(Tab.More))
        assertEquals(DashboardRoot, state.visibleKey)
    }

    @Test
    fun `selecting another tab keeps every stack and re-selecting the active tab pops to its root`() {
        val withDetail = TabsState().push(ApartmentDetail(1))

        val onContracts = withDetail.selectTab(Tab.Contracts)
        assertEquals(Tab.Contracts, onContracts.selectedTab)
        assertEquals(listOf(DashboardRoot, ApartmentDetail(1)), onContracts.stack(Tab.Dashboard))

        val backOnDashboard = onContracts.selectTab(Tab.Dashboard)
        assertEquals(ApartmentDetail(1), backOnDashboard.visibleKey)

        assertEquals(listOf(DashboardRoot), backOnDashboard.selectTab(Tab.Dashboard).stack(Tab.Dashboard))
    }

    @Test
    fun `the more tab cannot be selected directly`() {
        assertThrows(IllegalArgumentException::class.java) { TabsState().selectTab(Tab.More) }
    }

    @Test
    fun `choosing the current more section pops to it and another section replaces the more stack`() {
        val onApartments = TabsState().openMoreSection(ApartmentsRoot)
        assertEquals(Tab.More, onApartments.selectedTab)
        assertEquals(listOf(ApartmentsRoot), onApartments.visibleStack)

        val withDetail = onApartments.push(ApartmentDetail(3))
        assertEquals(listOf(ApartmentsRoot), withDetail.openMoreSection(ApartmentsRoot).visibleStack)

        val onPersons = withDetail.openMoreSection(PersonsRoot)
        assertEquals(listOf(PersonsRoot), onPersons.visibleStack)

        assertThrows(IllegalArgumentException::class.java) { TabsState().openMoreSection(PaymentsRoot) }
    }

    @Test
    fun `push and pop work within the selected tab`() {
        val state = TabsState().selectTab(Tab.Contracts).push(ContractHistory(7, "Jan Kowalski"))
        assertEquals(listOf(ContractsRoot, ContractHistory(7, "Jan Kowalski")), state.visibleStack)
        assertEquals(listOf(DashboardRoot), state.stack(Tab.Dashboard))

        val popped = state.pop()
        assertEquals(Tab.Contracts, popped?.selectedTab)
        assertEquals(listOf(ContractsRoot), popped?.visibleStack)
    }

    @Test
    fun `pop on another tab root selects the dashboard and pop on the dashboard root exits`() {
        val onPayments = TabsState().push(ApartmentDetail(2)).selectTab(Tab.Payments)

        val popped = onPayments.pop()
        assertEquals(Tab.Dashboard, popped?.selectedTab)
        assertEquals(listOf(DashboardRoot, ApartmentDetail(2)), popped?.stack(Tab.Dashboard))

        assertNull(TabsState().pop())
    }

    @Test
    fun `the same apartment detail on the dashboard and on more are independent entries`() {
        val state = TabsState()
            .push(ApartmentDetail(1))
            .openMoreSection(ApartmentsRoot)
            .push(ApartmentDetail(1))

        val poppedMore = state.pop()
        assertEquals(listOf(ApartmentsRoot), poppedMore?.stack(Tab.More))
        assertEquals(listOf(DashboardRoot, ApartmentDetail(1)), poppedMore?.stack(Tab.Dashboard))
        assertNotEquals(state.stack(Tab.Dashboard), state.stack(Tab.More))
    }

    @Test
    fun `pushing the key already on top does nothing, so a double tap opens one screen`() {
        val once = TabsState().push(ApartmentDetail(1))

        assertEquals(once, once.push(ApartmentDetail(1)))
        assertEquals(listOf(DashboardRoot, ApartmentDetail(1)), once.push(ApartmentDetail(1)).visibleStack)
        assertEquals(
            listOf(DashboardRoot, ApartmentDetail(1), ApartmentDetail(2)),
            once.push(ApartmentDetail(2)).visibleStack,
        )
        assertEquals(TabsState(), TabsState().push(DashboardRoot))
    }
}

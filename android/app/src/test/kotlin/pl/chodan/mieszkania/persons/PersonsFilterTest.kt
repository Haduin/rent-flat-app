package pl.chodan.mieszkania.persons

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.chodan.mieszkania.R

class PersonsFilterTest {

    private val jan = PersonItem(1, "Jan", "Kowalski", "ABC123456", "polska", "RESIDENT")
    private val olena = PersonItem(2, "Olena", "Shevchenko", "FX998877", "ukraińska", "NON_RESIDENT")
    private val anna = PersonItem(3, "Anna", "Nowak", null, null, "RESIDENT")
    private val persons = listOf(jan, olena, anna)

    @Test
    fun `by default only residents are shown`() {
        assertEquals(listOf(jan, anna), PersonsFilter().apply(persons))
    }

    @Test
    fun `with the toggle off everyone is shown`() {
        assertEquals(persons, PersonsFilter(onlyResidents = false).apply(persons))
    }

    @Test
    fun `the search is trimmed, lower-cased and matched against the full name`() {
        assertEquals(listOf(jan), PersonsFilter(search = "  JAN KOW ").apply(persons))
        assertEquals(listOf(olena), PersonsFilter(search = "olena", onlyResidents = false).apply(persons))
        assertEquals(emptyList<PersonItem>(), PersonsFilter(search = "olena").apply(persons))
    }

    @Test
    fun `the search matches the document number and skips persons without one`() {
        assertEquals(listOf(olena), PersonsFilter(search = "fx99", onlyResidents = false).apply(persons))
        assertEquals(listOf(jan), PersonsFilter(search = "abc").apply(persons))
    }

    @Test
    fun `the empty text depends on whether a search is typed`() {
        assertEquals(R.string.persons_empty_search, PersonsFilter(search = "x").emptyText)
        assertEquals(R.string.persons_empty, PersonsFilter(search = "   ").emptyText)
        assertEquals(R.string.persons_empty, PersonsFilter().emptyText)
    }
}

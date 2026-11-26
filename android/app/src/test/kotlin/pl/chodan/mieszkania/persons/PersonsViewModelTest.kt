package pl.chodan.mieszkania.persons

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pl.chodan.mieszkania.MainDispatcherRule
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.auth.FakeAuthRepository
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.state.LoadErrorKind
import pl.chodan.mieszkania.ui.state.LoadState
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.UserMessage

class PersonsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()

    private val jan = PersonItem(1, "Jan", "Kowalski", "ABC123456", "polska", "RESIDENT")
    private val olena = PersonItem(2, "Olena", "Shevchenko", "FX998877", "ukraińska", "NON_RESIDENT")
    private val persons = listOf(jan, olena)
    private val values = PersonValues("TEST-android", "Osoba", "XY123", "polska")

    private var loadCalls = 0
    private val created = mutableListOf<PersonValues>()
    private val updated = mutableListOf<Triple<Int, PersonValues, String>>()

    private fun viewModel(
        vararg results: ApiResult<List<PersonItem>>,
        createResult: ApiResult<Unit> = ApiResult.Success(Unit),
        updateResult: ApiResult<Unit> = ApiResult.Success(Unit),
    ): PersonsViewModel {
        val queue = ArrayDeque(results.toList())
        return PersonsViewModel(
            loadPersons = {
                loadCalls++
                queue.removeFirst()
            },
            createPerson = { values ->
                created += values
                createResult
            },
            updatePerson = { id, values, status ->
                updated += Triple(id, values, status)
                updateResult
            },
            authRepository = authRepository,
        ).also { it.onVisible() }
    }

    private fun TestScope.collectMessages(viewModel: PersonsViewModel): List<UserMessage> =
        mutableListOf<UserMessage>().also { messages ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.messages.toList(messages) }
        }

    private fun PersonsViewModel.fill() {
        onFieldChange(PersonField.FirstName, " ${values.firstName} ")
        onFieldChange(PersonField.LastName, values.lastName)
        onFieldChange(PersonField.DocumentNumber, values.documentNumber)
        onFieldChange(PersonField.Nationality, values.nationality)
    }

    @Test
    fun `the first visibility loads and shows the residents, and the toggle off shows everyone`() = runTest {
        val viewModel = viewModel(ApiResult.Success(persons))
        assertEquals(LoadState.Loading, viewModel.state.value)
        advanceUntilIdle()

        assertEquals(LoadState.Content(listOf(jan)), viewModel.state.value)

        viewModel.onOnlyResidentsChange(false)
        advanceUntilIdle()
        assertEquals(LoadState.Content(persons), viewModel.state.value)
    }

    @Test
    fun `a search with no match is the empty state and a failed load is the error state`() = runTest {
        val viewModel = viewModel(ApiResult.Success(persons))
        val failing = viewModel(ApiResult.ServerError(null, null, emptyList()))
        advanceUntilIdle()

        viewModel.onSearchChange("nikt")
        advanceUntilIdle()

        assertEquals(LoadState.Empty(), viewModel.state.value)
        assertEquals("nikt", viewModel.filter.value.search)
        assertEquals(LoadState.Error(LoadErrorKind.Fallback), failing.state.value)
    }

    @Test
    fun `a created person shows the success message, turns the toggle off and reloads`() = runTest {
        val viewModel = viewModel(ApiResult.Success(persons), ApiResult.Success(persons))
        val messages = collectMessages(viewModel)
        advanceUntilIdle()

        viewModel.openCreateForm()
        viewModel.fill()
        viewModel.submitForm()
        assertEquals(true, viewModel.form.value?.inProgress)
        advanceUntilIdle()

        assertEquals(listOf(values), created)
        assertNull(viewModel.form.value)
        assertEquals(false, viewModel.filter.value.onlyResidents)
        assertEquals(listOf(UserMessage(UiText.Resource(R.string.persons_created))), messages)
        assertEquals(2, loadCalls)
    }

    @Test
    fun `an edited person is sent with its current status and shows the success message`() = runTest {
        val viewModel = viewModel(ApiResult.Success(persons), ApiResult.Success(persons))
        val messages = collectMessages(viewModel)
        advanceUntilIdle()

        viewModel.openEditForm(olena)
        viewModel.fill()
        viewModel.submitForm()
        advanceUntilIdle()

        assertEquals(listOf(Triple(2, values, "NON_RESIDENT")), updated)
        assertNull(viewModel.form.value)
        assertEquals(true, viewModel.filter.value.onlyResidents)
        assertEquals(listOf(UserMessage(UiText.Resource(R.string.persons_updated))), messages)
        assertEquals(2, loadCalls)
    }

    @Test
    fun `a failed edit keeps the form open with the field errors and the banner`() = runTest {
        val failure = ApiResult.ServerError(
            "VALIDATION_FAILED",
            "Nieprawidłowe dane",
            listOf("documentNumber: Numer jest zajęty", "Podaj co najmniej jedno pole do zmiany"),
        )
        val viewModel = viewModel(ApiResult.Success(persons), updateResult = failure)
        val messages = collectMessages(viewModel)
        advanceUntilIdle()

        viewModel.openEditForm(jan)
        viewModel.submitForm()
        advanceUntilIdle()

        val form = checkNotNull(viewModel.form.value)
        assertEquals(false, form.inProgress)
        assertEquals(UiText.Raw("Numer jest zajęty"), form.field(PersonField.DocumentNumber).visibleError)
        assertEquals(
            UserMessage(
                UiText.Resource(R.string.persons_update_failed),
                UiText.Raw("Nieprawidłowe dane: Podaj co najmniej jedno pole do zmiany"),
            ),
            form.banner,
        )
        assertTrue(messages.isEmpty())
        assertEquals(1, loadCalls)
    }

    @Test
    fun `an invalid form is not sent`() = runTest {
        val viewModel = viewModel(ApiResult.Success(persons))
        advanceUntilIdle()

        viewModel.openCreateForm()
        viewModel.submitForm()
        advanceUntilIdle()

        assertTrue(created.isEmpty())
        assertEquals(
            UiText.Resource(R.string.persons_first_name_required),
            viewModel.form.value?.field(PersonField.FirstName)?.visibleError,
        )
    }

    @Test
    fun `an expired session on load or on save expires it`() = runTest {
        viewModel(ApiResult.SessionExpired)
        val viewModel = viewModel(ApiResult.Success(persons), createResult = ApiResult.SessionExpired)
        advanceUntilIdle()
        assertEquals(1, authRepository.expireSessionCalls)

        viewModel.openCreateForm()
        viewModel.fill()
        viewModel.submitForm()
        advanceUntilIdle()

        assertNull(viewModel.form.value)
        assertEquals(2, authRepository.expireSessionCalls)
    }
}

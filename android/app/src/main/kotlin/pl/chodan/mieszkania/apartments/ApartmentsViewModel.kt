package pl.chodan.mieszkania.apartments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pl.chodan.mieszkania.auth.AuthRepository
import pl.chodan.mieszkania.network.ApiResult

fun interface LoadApartments {
    suspend operator fun invoke(): ApiResult<List<ApartmentItem>>
}

sealed interface ApartmentsErrorKind {
    data object Network : ApartmentsErrorKind
    data class Message(val text: String) : ApartmentsErrorKind
    data object Fallback : ApartmentsErrorKind
}

sealed interface ApartmentsUiState {
    data object Loading : ApartmentsUiState

    data class Content(val items: List<ApartmentItem>, val isRefreshing: Boolean = false) : ApartmentsUiState {
        val apartmentCount: Int get() = items.size
        val roomCount: Int get() = items.sumOf { it.rooms.size }
    }

    data class Empty(val isRefreshing: Boolean = false) : ApartmentsUiState

    data class Error(val kind: ApartmentsErrorKind, val isRefreshing: Boolean = false) : ApartmentsUiState
}

@HiltViewModel
class ApartmentsViewModel @Inject constructor(
    private val loadApartments: LoadApartments,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val mutableState = MutableStateFlow<ApartmentsUiState>(ApartmentsUiState.Loading)
    val state: StateFlow<ApartmentsUiState> = mutableState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun retry() {
        mutableState.value = ApartmentsUiState.Loading
        load()
    }

    fun refresh() {
        mutableState.value = when (val current = mutableState.value) {
            ApartmentsUiState.Loading -> return
            is ApartmentsUiState.Content -> current.copy(isRefreshing = true)
            is ApartmentsUiState.Empty -> current.copy(isRefreshing = true)
            is ApartmentsUiState.Error -> current.copy(isRefreshing = true)
        }
        load()
    }

    fun logout() {
        viewModelScope.launch { authRepository.logout() }
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            when (val result = loadApartments()) {
                is ApiResult.Success -> mutableState.value = result.data.toUiState()
                is ApiResult.ServerError -> mutableState.value = ApartmentsUiState.Error(
                    result.message?.let(ApartmentsErrorKind::Message) ?: ApartmentsErrorKind.Fallback,
                )
                ApiResult.NetworkError -> mutableState.value = ApartmentsUiState.Error(ApartmentsErrorKind.Network)
                ApiResult.SessionExpired -> authRepository.expireSession()
            }
        }
    }

    private fun List<ApartmentItem>.toUiState(): ApartmentsUiState =
        if (isEmpty()) ApartmentsUiState.Empty() else ApartmentsUiState.Content(items = this)
}

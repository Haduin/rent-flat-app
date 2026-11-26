package pl.chodan.mieszkania.apartments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.auth.AuthRepository
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.network.map
import pl.chodan.mieszkania.ui.form.FormSubmitController
import pl.chodan.mieszkania.ui.state.ActionReporter
import pl.chodan.mieszkania.ui.state.KeyedScreenLoader
import pl.chodan.mieszkania.ui.state.LoadState
import pl.chodan.mieszkania.ui.state.PendingConfirm
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.UserMessage
import pl.chodan.mieszkania.ui.state.roomDeleteFailureMessage

fun interface RenameApartment {
    suspend operator fun invoke(apartmentId: Int, name: String): ApiResult<Unit>
}

fun interface CreateRoom {
    suspend operator fun invoke(apartmentId: Int, name: String): ApiResult<Unit>
}

fun interface RenameRoom {
    suspend operator fun invoke(apartmentId: Int, roomId: Int, name: String): ApiResult<Unit>
}

fun interface DeleteRoom {
    suspend operator fun invoke(apartmentId: Int, roomId: Int): ApiResult<Unit>
}

/**
 * One apartment's detail. The entry passes its key's id through [onVisible], because Nav3 fills no SavedStateHandle;
 * the entry-scoped ViewModel store keeps one instance per entry, so the id never changes. Content null never
 * appears: a missing apartment is the Empty (not found) state.
 */
@HiltViewModel
class ApartmentDetailViewModel @Inject constructor(
    loadApartmentsOverview: LoadApartmentsOverview,
    private val renameApartment: RenameApartment,
    private val createRoom: CreateRoom,
    private val renameRoom: RenameRoom,
    private val deleteRoom: DeleteRoom,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val loader = KeyedScreenLoader<Int, ApartmentItem?>(
        scope = viewModelScope,
        onSessionExpired = authRepository::expireSession,
        isEmpty = { null == it },
        fetch = { apartmentId -> loadApartmentsOverview().map { apartments -> apartments.find { apartmentId == it.id } } },
    )
    private val nameFormController =
        FormSubmitController<NameFormState, NameRequest>(onSessionExpired = authRepository::expireSession)
    private val actions = ActionReporter(authRepository::expireSession, loader::reloadSilently)
    private val mutableRoomDelete = MutableStateFlow<PendingConfirm<RoomItem>?>(null)

    val state: StateFlow<LoadState<ApartmentItem?>> = loader.state
    val messages: Flow<UserMessage> = merge(loader.messages, actions.messages)
    val nameForm: StateFlow<NameFormState?> = nameFormController.state
    val roomDelete: StateFlow<PendingConfirm<RoomItem>?> = mutableRoomDelete.asStateFlow()

    fun onVisible(apartmentId: Int) = loader.onVisible(apartmentId)

    fun refresh() = loader.refresh()

    fun retry() = loader.retry()

    fun openRenameApartment(currentName: String) =
        nameFormController.open(nameForm(NameFormTarget.RenameApartment, currentName))

    fun openAddRoom() = nameFormController.open(nameForm(NameFormTarget.NewRoom))

    fun openRenameRoom(room: RoomItem) =
        nameFormController.open(nameForm(NameFormTarget.RenameRoom(room.id), room.name))

    fun onNameChange(value: String) = nameFormController.update { it.edit(value) }

    fun onNameBlur() = nameFormController.update { it.blur() }

    fun dismissNameForm() = nameFormController.dismiss()

    fun submitName() {
        val apartmentId = loader.key ?: return
        val (target, name) = nameFormController.startSubmit() ?: return
        // Chosen before the launch: this screen never opens NewApartment, and if it ever did, the submit fails here, not in a coroutine.
        val send: suspend () -> ApiResult<Unit> = when (target) {
            NameFormTarget.RenameApartment -> suspend { renameApartment(apartmentId, name) }
            NameFormTarget.NewRoom -> suspend { createRoom(apartmentId, name) }
            is NameFormTarget.RenameRoom -> suspend { renameRoom(apartmentId, target.roomId, name) }
            NameFormTarget.NewApartment -> error("New apartments are created from the list")
        }
        viewModelScope.launch {
            if (nameFormController.finish(send())) actions.succeeded(R.string.common_saved)
        }
    }

    fun askDeleteRoom(room: RoomItem) {
        mutableRoomDelete.value = PendingConfirm(room)
    }

    fun dismissDeleteRoom() {
        if (true != mutableRoomDelete.value?.inProgress) mutableRoomDelete.value = null
    }

    // The confirm stays open with a spinner while the request runs, then closes on either outcome.
    fun confirmDeleteRoom() {
        val apartmentId = loader.key ?: return
        val pending = mutableRoomDelete.value?.takeUnless { it.inProgress } ?: return
        mutableRoomDelete.value = pending.copy(inProgress = true)
        viewModelScope.launch {
            val result = deleteRoom(apartmentId, pending.item.id)
            mutableRoomDelete.value = null
            actions.report(result, success = R.string.apartments_room_deleted) {
                roomDeleteFailureMessage(UiText.Resource(R.string.apartments_room_delete_failed), it)
            }
        }
    }
}

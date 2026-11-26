package pl.chodan.mieszkania.apartments

import androidx.annotation.StringRes
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.form.FieldState
import pl.chodan.mieszkania.ui.form.SubmittableForm
import pl.chodan.mieszkania.ui.form.requiredText
import pl.chodan.mieszkania.ui.form.submitFailure
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.UserMessage

private const val NAME_MAX_LENGTH = 255

/** What the shared name form saves; each target has its web dialog title and field label. */
sealed class NameFormTarget(@StringRes val title: Int, @StringRes val label: Int) {
    data object NewApartment : NameFormTarget(R.string.apartments_new_title, R.string.apartments_name_label)
    data object RenameApartment : NameFormTarget(R.string.apartments_rename_title, R.string.apartments_name_label)
    data object NewRoom : NameFormTarget(R.string.apartments_new_room_title, R.string.apartments_room_name_label)
    data class RenameRoom(val roomId: Int) : NameFormTarget(R.string.apartments_rename_room_title, R.string.apartments_room_name_label)
}

enum class NameField { Name }

val NAME_SERVER_FIELDS: Map<String, NameField> = mapOf("name" to NameField.Name)

fun validateName(value: String): UiText? = requiredText(
    value = value,
    requiredMessage = UiText.Resource(R.string.apartments_name_required),
    maxLength = NAME_MAX_LENGTH,
    tooLongMessage = UiText.Resource(R.string.form_name_too_long, listOf(NAME_MAX_LENGTH)),
)

/** The target and trimmed name a valid name submit sends. */
typealias NameRequest = Pair<NameFormTarget, String>

data class NameFormState(
    val target: NameFormTarget,
    val name: FieldState<String>,
    override val inProgress: Boolean = false,
    val banner: UserMessage? = null,
) : SubmittableForm<NameFormState, NameRequest> {
    /** The trimmed name to send, or null while the name is invalid. */
    val validName: String? get() = name.value.takeIf { null == validateName(it) }?.trim()

    fun edit(value: String) = copy(name = name.edit(value, ::validateName))

    fun blur() = copy(name = name.blur(::validateName))

    override fun submit() = copy(name = name.submit(::validateName))

    override fun toRequest(): NameRequest? = validName?.let { target to it }

    override fun sending() = copy(inProgress = true, banner = null)

    override fun failed(result: ApiResult.Failure): NameFormState {
        val errors = submitFailure(UiText.Resource(R.string.apartments_name_save_failed), result, NAME_SERVER_FIELDS)
        val nameError = errors.fieldErrors[NameField.Name]
        return copy(
            inProgress = false,
            banner = errors.banner,
            name = if (null == nameError) name else name.withServerError(nameError),
        )
    }
}

fun nameForm(target: NameFormTarget, initialName: String = "") = NameFormState(target, FieldState(initialName))

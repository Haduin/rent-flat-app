package pl.chodan.mieszkania.ui.state

/** An open confirm dialog for [item]; while [inProgress] its request runs and the dialog can't be dismissed. */
data class PendingConfirm<T>(val item: T, val inProgress: Boolean = false)

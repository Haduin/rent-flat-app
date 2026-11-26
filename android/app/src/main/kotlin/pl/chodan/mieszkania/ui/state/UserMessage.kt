package pl.chodan.mieszkania.ui.state

/** A snackbar or in-form banner: the summary line, then an optional detail line. */
data class UserMessage(val summary: UiText, val detail: UiText? = null)

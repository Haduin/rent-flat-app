package pl.chodan.mieszkania.ui.form

private val AMOUNT_INPUT = Regex("""\d*([.,]\d{0,2})?""")
private val DAY_INPUT = Regex("""\d{0,2}""")
private val SPACES = Regex("""[\s ]""")

/** The amount field's next text: spaces are stripped, and an edit that breaks "digits, one `,`/`.`, 2 decimals" is ignored. */
fun filterAmountInput(current: String, proposed: String): String {
    val stripped = proposed.replace(SPACES, "")
    return if (AMOUNT_INPUT.matches(stripped)) stripped else current
}

/** Null when the text holds no number yet (empty or only a separator). */
fun parseAmount(text: String): Double? = text.replace(',', '.').toDoubleOrNull()

/** The day field's next text: at most two digits, anything else is ignored. */
fun filterDayInput(current: String, proposed: String): String =
    if (DAY_INPUT.matches(proposed)) proposed else current

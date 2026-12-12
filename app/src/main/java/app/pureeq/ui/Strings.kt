package app.pureeq.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource as composeString

/**
 * The screens' stringResource: the same text, with its last two words joined by a no-break space,
 * so a sentence that wraps never leaves one word alone on its last line. Short labels (fewer than
 * four words) and multi-line text are left as they are.
 */
@Composable
@ReadOnlyComposable
fun stringResource(@StringRes id: Int): String = noWidow(composeString(id))

@Composable
@ReadOnlyComposable
fun stringResource(@StringRes id: Int, vararg formatArgs: Any): String = noWidow(composeString(id, *formatArgs))

private const val NO_BREAK = ' '

/** A number and the word after it ("3 seconds", "6,000 headphones") stay on one line. */
private val NUMBER_WORD = Regex("""(?<=\d) (?=\p{L})""")

/**
 * Joins the last two words when the result stays short enough to move to a new line together, and
 * keeps every number with the word that follows it.
 */
internal fun noWidow(text: String): String {
    if ('\n' in text) return text
    return joinLastWords(NUMBER_WORD.replace(text, NO_BREAK.toString()))
}

private fun joinLastWords(text: String): String {
    val trimmed = text.trimEnd()
    val last = trimmed.lastIndexOf(' ')
    if (last <= 0) return text
    if (trimmed.count { it == ' ' } < 3) return text
    val before = trimmed.lastIndexOf(' ', last - 1)
    // Two long words joined could overflow a narrow line; leave those to break normally.
    if (trimmed.length - before - 1 > 22) return text
    return trimmed.substring(0, last) + NO_BREAK + trimmed.substring(last + 1) + text.substring(trimmed.length)
}

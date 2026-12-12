package app.pureeq.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class NoWidowTest {
    @Test fun joinsLastTwoWordsOfASentence() =
        assertEquals("Tap Yes each time you hear a beep.", noWidow("Tap Yes each time you hear a beep."))

    @Test fun leavesShortLabelsAlone() {
        assertEquals("Can't tell", noWidow("Can't tell"))
        assertEquals("Hear the difference", noWidow("Hear the difference"))
    }

    @Test fun leavesMultiLineTextAlone() = assertEquals("One two three\nfour five", noWidow("One two three\nfour five"))

    @Test fun skipsLongWordPairs() {
        val s = "Each point compares a band with extraordinarily-long hyphenated-words."
        assertEquals(s, noWidow(s))
    }

    @Test fun keepsTrailingSpace() = assertEquals("one two three four five ", noWidow("one two three four five "))

    @Test fun keepsNumbersWithTheirWord() = assertEquals(
        "PureEQ listens for 3\u00A0seconds and saves\u00A0nothing.",
        noWidow("PureEQ listens for 3 seconds and saves nothing."),
    )
}

package app.glose.domain.vocabulary

import org.junit.Assert.assertEquals
import org.junit.Test

class HighlightRangesTest {
    @Test
    fun findsWholeWordsCaseInsensitive() {
        assertEquals(
            listOf(2..8, 18..20),
            highlightRanges("a tracker with no ERC", listOf("tracker", "erc")),
        )
    }

    @Test
    fun ignoresMatchesInsideLongerWords() {
        assertEquals(emptyList<IntRange>(), highlightRanges("mercy", listOf("erc")))
    }

    @Test
    fun mergesOverlappingTerms() {
        assertEquals(
            listOf(4..12),
            highlightRanges("the base rate rose", listOf("base rate", "rate")),
        )
    }

    @Test
    fun findsEveryOccurrence() {
        assertEquals(listOf(0..2, 8..10), highlightRanges("ERC and ERC", listOf("erc")))
    }

    @Test
    fun ignoresBlankWordsAndEmptyText() {
        assertEquals(emptyList<IntRange>(), highlightRanges("some text", listOf("", "  ")))
        assertEquals(emptyList<IntRange>(), highlightRanges("", listOf("erc")))
    }

    @Test
    fun matchesMultiWordTermsAtEdges() {
        assertEquals(listOf(0..12), highlightRanges("loan to value", listOf("loan to value")))
    }

    @Test
    fun emptyWordListAndMissingWordGiveNothing() {
        assertEquals(emptyList<IntRange>(), highlightRanges("text", emptyList()))
        assertEquals(emptyList<IntRange>(), highlightRanges("text", listOf("absent")))
    }
}

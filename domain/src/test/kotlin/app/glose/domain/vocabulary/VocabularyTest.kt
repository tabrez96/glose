package app.glose.domain.vocabulary

import org.junit.Assert.assertEquals
import org.junit.Test

class VocabularyTest {
    @Test
    fun splitsOnCommasAndNewlines() = assertEquals(listOf("a", "b", "c"), parseVocabulary("a,b\nc"))

    @Test
    fun trimsAndDropsBlanks() = assertEquals(listOf("a", "b"), parseVocabulary(" a ,, \n b ,"))

    @Test
    fun dedupesCaseInsensitivelyKeepingFirst() = assertEquals(listOf("ERC", "LTV"), parseVocabulary("ERC, erc ,,\nLTV"))

    @Test
    fun emptyInputGivesEmptyList() = assertEquals(emptyList<String>(), parseVocabulary(""))

    @Test
    fun parsedWordsDriveHighlightRanges() {
        val text = "The ERC and the base rate"
        val ranges = highlightRanges(text, parseVocabulary("erc, base rate"))
        assertEquals(listOf("ERC", "base rate"), ranges.map { text.substring(it) })
    }
}

package app.glose.domain.prompt

import app.glose.domain.model.Segment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LengthLineTest {
    @Test
    fun countsWordsAcrossWhitespace() {
        assertEquals(3, countWords("  a  b\nc\t"))
        assertEquals(0, countWords(""))
    }

    @Test
    fun transcriptWordCountSumsSegments() {
        val segments = listOf("one two", "three").mapIndexed { i, t -> Segment(i.toLong(), 1, 0, 1, t, null, false) }
        assertEquals(3, transcriptWordCount(segments))
    }

    @Test
    fun exactWordsBelowOneThousand() {
        assertEquals("1 min transcript · 1 word", lengthLine(0, 1))
        assertEquals("1 min transcript · 0 words", lengthLine(0, 0))
        assertEquals("1 min transcript · 999 words", lengthLine(0, 999))
    }

    @Test
    fun roundsLargeCountsWithAbout() {
        assertEquals("1 min transcript · about 9,400 words", lengthLine(0, 9_400))
        assertEquals("1 min transcript · about 9,400 words", lengthLine(0, 9_449))
        assertEquals("1 min transcript · about 9,500 words", lengthLine(0, 9_450))
        assertEquals("1 min transcript · about 1,234,600 words", lengthLine(0, 1_234_567))
        assertEquals("48 min transcript · about 9,400 words", lengthLine(48 * 60_000L, 9_400))
    }

    @Test
    fun minutesRoundToNearestAndAtLeastOne() {
        assertEquals("1 min transcript · 0 words", lengthLine(0, 0))
        assertEquals("1 min transcript · 0 words", lengthLine(89_999, 0))
        assertEquals("2 min transcript · 0 words", lengthLine(90_000, 0))
        assertEquals("48 min transcript · 0 words", lengthLine(48 * 60_000L, 0))
    }

    @Test
    fun rejectsNegatives() {
        assertThrows(IllegalArgumentException::class.java) { lengthLine(-1, 0) }
        assertThrows(IllegalArgumentException::class.java) { lengthLine(0, -1) }
    }
}

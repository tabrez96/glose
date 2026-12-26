package app.glose.domain.prompt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TagEditingTest {
    @Test
    fun `tagRanges finds the three tags in order`() {
        val text = BuiltInTemplates.LEARN
        val ranges = tagRanges(text)
        assertEquals(listOf(CONTEXT_TAG, SPEAKERS_TAG, TRANSCRIPT_TAG), ranges.map { text.substring(it.first, it.last + 1) })
        assertEquals(text.indexOf(CONTEXT_TAG), ranges[0].first)
    }

    @Test
    fun `tagRanges ignores unknown tags`() {
        assertTrue(tagRanges("a {{foo}} b").isEmpty())
    }

    @Test
    fun `tagDisplayText keeps length and replaces only tag braces`() {
        val text = "x {{context}} {y} {{foo}}"
        val display = tagDisplayText(text)
        assertEquals(text.length, display.length)
        assertEquals("x   context   {y} {{foo}}", display)
    }

    @Test
    fun `snapToTag selects whole tag when cursor is inside`() {
        val text = "a $TRANSCRIPT_TAG b"
        assertEquals(TextSelection(2, 2 + TRANSCRIPT_TAG.length), snapToTag(text, TextSelection(6, 6)))
    }

    @Test
    fun `snapToTag leaves cursor at tag edge alone`() {
        val text = "a $TRANSCRIPT_TAG b"
        assertEquals(TextSelection(2, 2), snapToTag(text, TextSelection(2, 2)))
        val end = 2 + TRANSCRIPT_TAG.length
        assertEquals(TextSelection(end, end), snapToTag(text, TextSelection(end, end)))
    }

    @Test
    fun `snapToTag leaves ranged selection alone`() {
        val text = "a $TRANSCRIPT_TAG b"
        assertEquals(TextSelection(4, 8), snapToTag(text, TextSelection(4, 8)))
    }

    @Test
    fun `insertTag inserts missing tag at cursor with spaces`() {
        val edit = insertTag("abc", TextSelection(3, 3), TRANSCRIPT_TAG)
        assertEquals("abc $TRANSCRIPT_TAG", edit.text)
        assertEquals(TextSelection(edit.text.length, edit.text.length), edit.selection)
    }

    @Test
    fun `insertTag adds a trailing space before following text`() {
        val edit = insertTag("abcdef", TextSelection(3, 3), CONTEXT_TAG)
        assertEquals("abc $CONTEXT_TAG def", edit.text)
        assertEquals(TextSelection(4 + CONTEXT_TAG.length + 1, 4 + CONTEXT_TAG.length + 1), edit.selection)
    }

    @Test
    fun `insertTag replaces selection`() {
        val edit = insertTag("one two three", TextSelection(4, 7), SPEAKERS_TAG)
        assertEquals("one ${SPEAKERS_TAG} three", edit.text)
    }

    @Test
    fun `insertTag selects existing tag instead of inserting`() {
        val text = "a $TRANSCRIPT_TAG b"
        val edit = insertTag(text, TextSelection(0, 0), TRANSCRIPT_TAG)
        assertEquals(text, edit.text)
        assertEquals(TextSelection(2, 2 + TRANSCRIPT_TAG.length), edit.selection)
    }

    @Test
    fun `insertTag clamps selection beyond text`() {
        val edit = insertTag("abc", TextSelection(50, 60), CONTEXT_TAG)
        assertEquals("abc $CONTEXT_TAG", edit.text)
    }
}

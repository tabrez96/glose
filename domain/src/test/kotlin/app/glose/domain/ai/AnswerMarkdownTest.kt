package app.glose.domain.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnswerMarkdownTest {
    @Test
    fun `headings, bold, lists and paragraphs are parsed`() {
        val blocks =
            parseAnswerMarkdown(
                """
                ## Key terms
                **LTV** is loan-to-value.
                It is a ratio.

                - First
                * Second **bold**
                1. One
                2) Two
                """.trimIndent(),
            )
        assertEquals(
            listOf(
                MarkdownBlock.Heading(listOf(MarkdownSpan("Key terms"))),
                MarkdownBlock.Paragraph(
                    listOf(MarkdownSpan("LTV", true), MarkdownSpan(" is loan-to-value. It is a ratio.")),
                ),
                MarkdownBlock.ListItem("•", listOf(MarkdownSpan("First"))),
                MarkdownBlock.ListItem("•", listOf(MarkdownSpan("Second "), MarkdownSpan("bold", true))),
                MarkdownBlock.ListItem("1.", listOf(MarkdownSpan("One"))),
                MarkdownBlock.ListItem("2.", listOf(MarkdownSpan("Two"))),
            ),
            blocks,
        )
    }

    @Test
    fun `all three heading levels and closing hashes work`() {
        val blocks = parseAnswerMarkdown("# A\n### B ###")
        assertEquals(
            listOf(MarkdownBlock.Heading(listOf(MarkdownSpan("A"))), MarkdownBlock.Heading(listOf(MarkdownSpan("B")))),
            blocks,
        )
    }

    @Test
    fun `a line starting with bold is not a bullet`() {
        val blocks = parseAnswerMarkdown("**Term**: meaning")
        assertEquals(
            listOf(MarkdownBlock.Paragraph(listOf(MarkdownSpan("Term", true), MarkdownSpan(": meaning")))),
            blocks,
        )
    }

    @Test
    fun `an unmatched bold marker stays as text`() {
        assertEquals(listOf(MarkdownSpan("a **b")), parseSpans("a **b"))
        assertEquals(listOf(MarkdownSpan("a "), MarkdownSpan("b", true), MarkdownSpan(" c **d")), parseSpans("a **b** c **d"))
    }

    @Test
    fun `empty text has no blocks`() {
        assertEquals(emptyList<MarkdownBlock>(), parseAnswerMarkdown(""))
        assertEquals(emptyList<MarkdownBlock>(), parseAnswerMarkdown("\n \n"))
    }

    private fun answer(
        id: Long,
        status: AiAnswerStatus = AiAnswerStatus.DONE,
    ) = AiAnswer(id, 1, AiProvider.CLAUDE, "Sonnet", "Learn", "r", "t", status, null, id)

    @Test
    fun `position counts kept answers newest first and skips failed ones`() {
        val list = listOf(answer(4), answer(3, AiAnswerStatus.FAILED), answer(2), answer(1))
        assertEquals(AnswerPosition(3, 3, 2, null), answerPosition(list, 4))
        assertEquals(AnswerPosition(2, 3, 1, 4), answerPosition(list, 2))
        assertEquals(AnswerPosition(1, 3, null, 2), answerPosition(list, 1))
        assertNull(answerPosition(list, 3))
    }

    @Test
    fun `a single answer has no pager`() {
        assertNull(answerPosition(listOf(answer(1), answer(2, AiAnswerStatus.FAILED)), 1))
    }
}

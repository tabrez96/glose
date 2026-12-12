package app.glose.domain.prompt

import app.glose.domain.model.BuiltInMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TemplatesTest {
    private val all = listOf(BuiltInTemplates.LEARN, BuiltInTemplates.MEETING, BuiltInTemplates.NEW_MODE)

    @Test
    fun builtInTemplatesContainMisheardTermsInstruction() {
        all.forEach { assertTrue(MISHEARD_TERMS_LINE in it) }
    }

    @Test
    fun builtInTemplatesContainAllTags() {
        all.forEach { t -> listOf(CONTEXT_TAG, SPEAKERS_TAG, TRANSCRIPT_TAG).forEach { assertTrue(it in t) } }
    }

    @Test
    fun builtInTemplatesAreValid() {
        all.forEach { assertNull(validateTemplate(it)) }
    }

    @Test
    fun templateWithoutTranscriptTagIsRejected() {
        listOf("Explain {{context}}", "", "{{Transcript}}").forEach {
            assertEquals(TemplateProblem.MISSING_TRANSCRIPT_TAG, validateTemplate(it))
        }
    }

    @Test
    fun forModeReturnsMatchingTemplate() {
        assertEquals(BuiltInTemplates.LEARN, BuiltInTemplates.forMode(BuiltInMode.LEARN))
        assertEquals(BuiltInTemplates.MEETING, BuiltInTemplates.forMode(BuiltInMode.MEETING))
    }
}

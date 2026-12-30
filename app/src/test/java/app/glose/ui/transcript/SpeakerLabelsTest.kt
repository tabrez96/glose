package app.glose.ui.transcript

import androidx.compose.ui.graphics.Color
import app.glose.domain.model.Speaker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeakerLabelsTest {
    private fun speaker(
        index: Int,
        name: String?,
        role: String? = null,
    ) = Speaker(index.toLong(), 1, index, name, role, null)

    @Test
    fun namedWithRole() {
        val label = speakerLabel(speaker(1, "Priya Nair", "adviser"))
        assertEquals("Priya Nair (adviser)", label.label)
        assertEquals("P", label.initial)
        assertTrue(label.named)
    }

    @Test
    fun namedWithoutRole() {
        val label = speakerLabel(speaker(1, "You"))
        assertEquals("You", label.label)
        assertEquals("Y", label.initial)
    }

    @Test
    fun unnamedUsesNumber() {
        val label = speakerLabel(speaker(3, null))
        assertEquals("Speaker 3", label.label)
        assertEquals("3", label.initial)
        assertFalse(label.named)
        assertFalse(speakerLabel(speaker(2, "   ")).named)
    }

    @Test
    fun initialIsTrimmedAndUppercase() {
        assertEquals("P", speakerLabel(speaker(1, "  priya")).initial)
    }

    @Test
    fun colourWrapsAfterFour() {
        val colours = listOf(Color.Red, Color.Green, Color.Blue, Color.Black)
        assertEquals(Color.Red, speakerColor(colours, 1))
        assertEquals(Color.Black, speakerColor(colours, 4))
        assertEquals(Color.Red, speakerColor(colours, 5))
    }
}

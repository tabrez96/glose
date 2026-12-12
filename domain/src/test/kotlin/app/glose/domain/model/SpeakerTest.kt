package app.glose.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeakerTest {
    private fun speaker(
        name: String?,
        role: String?,
        index: Int = 1,
    ) = Speaker(1, 1, index, name, role, null)

    @Test
    fun labelWithNameAndRole() = assertEquals("Priya Nair (adviser)", speaker("Priya Nair", "adviser").label())

    @Test
    fun labelWithNameOnly() {
        assertEquals("You", speaker("You", null).label())
        assertEquals("You", speaker("You", "  ").label())
    }

    @Test
    fun labelUnnamedIsSpeakerN() {
        assertEquals("Speaker 2", speaker(null, null, 2).label())
        assertEquals("Speaker 2", speaker(" ", "adviser", 2).label())
    }

    @Test
    fun labelTrimsWhitespace() = assertEquals("Ana (lead)", speaker("  Ana ", " lead ").label())
}

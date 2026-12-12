package app.glose.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class GloseColorsTest {
    @Test
    fun lightMatchesUxThemes() {
        val c = LightGloseColors
        assertEquals(Color(0xFFFBF8F3), c.paper)
        assertEquals(Color(0xFFFFFFFF), c.surface)
        assertEquals(Color(0xFFE6E0D6), c.line)
        assertEquals(Color(0xFF1D2440), c.ink)
        assertEquals(Color(0xFF5B6178), c.muted)
        assertEquals(Color(0xFF1D2B4F), c.primary)
        assertEquals(Color(0xFFFFFFFF), c.onPrimary)
        assertEquals(Color(0xFFFCEBC4), c.highlightedWord)
        assertEquals(Color(0xFF1D2440), c.highlightedWordText)
        assertEquals(Color(0xFFFFF4DA), c.playingSegment)
        assertEquals(Color(0xFFF2B544), c.playingSegmentBorder)
        assertEquals(Color(0xFFEEF0F6), c.neutral)
        assertEquals(false, c.isDark)
    }

    @Test
    fun darkMatchesUxThemes() {
        val c = DarkGloseColors
        assertEquals(Color(0xFF14182A), c.paper)
        assertEquals(Color(0xFF1E2338), c.surface)
        assertEquals(Color(0xFF343A55), c.line)
        assertEquals(Color(0xFFF2EFE8), c.ink)
        assertEquals(Color(0xFFB7BBCC), c.muted)
        assertEquals(Color(0xFFF2B544), c.primary)
        assertEquals(Color(0xFF1D2440), c.onPrimary)
        assertEquals(Color(0xFF5A4414), c.highlightedWord)
        assertEquals(Color(0xFFFFF3D6), c.highlightedWordText)
        assertEquals(Color(0xFF3A3118), c.playingSegment)
        assertEquals(Color(0xFFF2B544), c.playingSegmentBorder)
        assertEquals(Color(0xFF2A3050), c.neutral)
        assertEquals(true, c.isDark)
    }

    @Test
    fun sharedColoursAreTheSameInBothThemes() {
        assertEquals(LightGloseColors.record, DarkGloseColors.record)
        assertEquals(LightGloseColors.danger, DarkGloseColors.danger)
        assertEquals(LightGloseColors.speakers, DarkGloseColors.speakers)
        assertEquals(Color(0xFFC8442F), LightGloseColors.record)
        assertEquals(Color(0xFFB3261E), LightGloseColors.danger)
    }
}

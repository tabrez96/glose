package app.glose.domain.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DotMatrixTest {
    @Test
    fun everyDigitIsFiveBySevenAndDistinct() {
        val glyphs = ('0'..'9').map { DotMatrix.glyph(it) }
        for (g in glyphs) {
            assertEquals(7, g.size)
            assertTrue(g.all { it.length == 5 })
        }
        assertEquals(10, glyphs.toSet().size)
    }

    @Test
    fun rendersEachDigitAsItsPattern() {
        val expected =
            mapOf(
                '0' to listOf(".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."),
                '1' to listOf("..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."),
                '2' to listOf(".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"),
                '3' to listOf("#####", "...#.", "..#..", "...#.", "....#", "#...#", ".###."),
                '4' to listOf("...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."),
                '5' to listOf("#####", "#....", "####.", "....#", "....#", "#...#", ".###."),
                '6' to listOf("..##.", ".#...", "#....", "####.", "#...#", "#...#", ".###."),
                '7' to listOf("#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."),
                '8' to listOf(".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."),
                '9' to listOf(".###.", "#...#", "#...#", ".####", "....#", "...#.", ".##.."),
            )
        for ((digit, rows) in expected) {
            assertEquals("digit $digit", rows, DotMatrix.render(digit.toString()).toRows())
        }
    }

    @Test
    fun colonIsOneColumnWithTwoDots() {
        assertEquals(listOf(".", ".", "#", ".", "#", ".", "."), DotMatrix.render(":").toRows())
    }

    @Test
    fun rendersSingleDigitAsItsGlyph() {
        assertEquals(DotMatrix.glyph('7'), DotMatrix.render("7").toRows())
    }

    @Test
    fun rendersTimerWithGapsBetweenGlyphs() {
        val grid = DotMatrix.render("12:47")
        assertEquals(25, grid.width)
        assertEquals(7, grid.height)
        val parts = "12:47".map { DotMatrix.glyph(it) }
        val expected = (0 until 7).map { y -> parts.joinToString(".") { it[y] } }
        assertEquals(expected, grid.toRows())
        for (x in listOf(5, 11, 13, 19)) {
            assertTrue((0 until 7).none { grid.isLit(x, it) })
        }
        assertTrue(grid.isLit(12, 2))
        assertTrue(grid.isLit(12, 4))
        assertFalse(grid.isLit(12, 3))
    }

    @Test
    fun rendersHourTimer() {
        assertEquals(33, DotMatrix.render("1:02:03").width)
    }

    @Test
    fun rendersTitle() {
        assertEquals(29, DotMatrix.render("GLOSE").width)
    }

    @Test
    fun rejectsUnsupportedCharacterAndEmptyText() {
        assertThrows(IllegalArgumentException::class.java) { DotMatrix.render("A") }
        assertThrows(IllegalArgumentException::class.java) { DotMatrix.render("") }
        assertThrows(IllegalArgumentException::class.java) { DotMatrix.glyph('A') }
        assertFalse(DotMatrix.supports('A'))
        assertTrue(DotMatrix.supports(':'))
    }

    @Test
    fun isLitMatchesRows() {
        val grid = DotMatrix.render("12:47")
        val rows = grid.toRows()
        for (y in 0 until grid.height) {
            for (x in 0 until grid.width) {
                assertEquals(rows[y][x] == '#', grid.isLit(x, y))
            }
        }
    }

    @Test
    fun gridRejectsWrongCellCount() {
        assertThrows(IllegalArgumentException::class.java) { DotGrid(2, 2, BooleanArray(3)) }
    }
}

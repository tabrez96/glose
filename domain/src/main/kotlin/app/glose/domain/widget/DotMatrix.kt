package app.glose.domain.widget

/** A grid of dots, [width] columns by [height] rows; row 0 is the top. */
class DotGrid(
    val width: Int,
    val height: Int,
    private val cells: BooleanArray,
) {
    init {
        require(cells.size == width * height) { "Expected ${width * height} cells, got ${cells.size}" }
    }

    fun isLit(
        x: Int,
        y: Int,
    ): Boolean = cells[y * width + x]

    /** One string per row, '#' for a lit dot and '.' for an unlit one. */
    fun toRows(): List<String> = (0 until height).map { y -> (0 until width).joinToString("") { x -> if (isLit(x, y)) "#" else "." } }
}

object DotMatrix {
    const val ROWS = 7

    /** Unlit columns between two glyphs. */
    const val GAP = 1

    private val glyphs: Map<Char, List<String>> =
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
            ':' to listOf(".", ".", "#", ".", "#", ".", "."),
            'G' to listOf(".###.", "#...#", "#....", "#.###", "#...#", "#...#", ".###."),
            'L' to listOf("#....", "#....", "#....", "#....", "#....", "#....", "#####"),
            'O' to listOf(".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."),
            'S' to listOf(".####", "#....", "#....", ".###.", "....#", "....#", "####."),
            'E' to listOf("#####", "#....", "#....", "####.", "#....", "#....", "#####"),
        )

    /** Lit-dot patterns for the characters the widgets draw; every row of a glyph has the same width. */
    fun glyph(c: Char): List<String> = requireNotNull(glyphs[c]) { "Unsupported character: '$c'" }

    fun supports(c: Char): Boolean = c in glyphs

    /** Renders [text] left to right with [GAP] blank columns between glyphs. */
    fun render(text: String): DotGrid {
        require(text.isNotEmpty()) { "text must not be empty" }
        val parts = text.map { glyph(it) }
        val rows =
            (0 until ROWS).map { y ->
                parts.joinToString(".".repeat(GAP)) { it[y] }
            }
        val width = rows.first().length
        val cells = BooleanArray(width * ROWS) { rows[it / width][it % width] == '#' }
        return DotGrid(width, ROWS, cells)
    }
}

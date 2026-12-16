package org.odclcslkrpb5k.frogs.core

/**
 * A picture as rows of characters, one per pixel, each looked up in a palette ('.' is clear). The
 * game's art is these grids and nothing else: original by construction, tiny, and checked by a test
 * (every row the same width, every character a color).
 */
class Sprite(val name: String, val rows: List<String>) {
    val width: Int = rows.firstOrNull()?.length ?: 0
    val height: Int = rows.size

    /** ARGB per pixel, row by row, with [palette]. */
    fun pixels(palette: Map<Char, Int> = Sprites.PALETTE): IntArray =
        IntArray(width * height) { i -> palette.getValue(rows[i / width][i % width]) }
}

/** The game's colors: the palette the models of cubes are drawn in, and each frog's own. */
object Sprites {
    val PALETTE: Map<Char, Int> =
        mapOf(
            '.' to 0x00000000,
            'W' to 0xFFFFFFFF.toInt(),
            'K' to 0xFF1A1A2E.toInt(), // dark
            'B' to 0xFF42A5F5.toInt(), // blue
            'b' to 0xFF1565C0.toInt(), // deep blue
            'C' to 0xFF4DD0E1.toInt(), // cyan
            'Y' to 0xFFFFD54F.toInt(), // yellow
            'O' to 0xFFFF8F00.toInt(), // orange
            'R' to 0xFFE53935.toInt(), // red
            'd' to 0xFF8E1B1B.toInt(), // dark red
            'G' to 0xFF66BB6A.toInt(), // green
            'g' to 0xFF2E7D32.toInt(), // dark green
            'P' to 0xFFF06292.toInt(), // pink
            'V' to 0xFF9575CD.toInt(), // violet
            'v' to 0xFF5E35B1.toInt(), // dark violet
            'S' to 0xFFB0BEC5.toInt(), // silver
            's' to 0xFF607D8B.toInt(), // grey
            'E' to 0xFF101010.toInt(), // eye
            'F' to 0xFF43A047.toInt(), // a frog's body (the tree frog's; each frog has its own)
            'f' to 0xFF1B5E20.toInt(), // a frog's dark (legs, spots)
            'Q' to 0xFFDCE775.toInt(), // a frog's belly
        )

    /** Each frog's colors, over the palette: body, dark, belly. */
    fun of(kind: FrogKind): Map<Char, Int> = FROG_COLORS.getValue(kind)

    private val FROG_COLORS: Map<FrogKind, Map<Char, Int>> =
        mapOf(
            FrogKind.TREE to frog(0xFF43A047, 0xFF1B5E20, 0xFFDCE775),
            FrogKind.BULL to frog(0xFF7B7F3A, 0xFF4E4A22, 0xFFE6D99A),
            FrogKind.BLUE to frog(0xFF1E88E5, 0xFF0D2B6B, 0xFF90CAF9),
            FrogKind.GOLDEN to frog(0xFFFDD835, 0xFFF9A825, 0xFFFFF59D),
            FrogKind.TOMATO to frog(0xFFF4511E, 0xFFB23A12, 0xFFFFAB91),
        )

    private fun frog(body: Long, dark: Long, belly: Long): Map<Char, Int> =
        PALETTE + mapOf('F' to body.toInt(), 'f' to dark.toInt(), 'Q' to belly.toInt())

    /** The pictures drawn as grids (the frogs and bugs are models of cubes, the icons smooth). */
    val ALL: List<Sprite> = emptyList()
}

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

/** Every picture in the game, and its colors. */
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

    /** A frog sitting, side on, facing right (body F, dark f, belly Q: each frog's own colors). */
    val FROG: Sprite =
        Sprite(
            "frog",
            listOf(
                "..........WE....",
                ".........FFFF...",
                "..FFFFFFFFFFFF..",
                ".FFFFFFFFFFFFFF.",
                "FFFFFFFFFFFFFQQQ",
                "FFfFFFFFFFFQQQQ.",
                ".FffFFFFFQQQQ...",
                "..ffff..ffQ.....",
                ".ffff..fff......",
                "fffff.ffff......",
            ),
        )

    /** A frog in mid-leap, stretched out, legs trailing. */
    val FROG_LEAP: Sprite =
        Sprite(
            "frog_leap",
            listOf(
                "............WE..",
                "...........FFFF.",
                "......FFFFFFFFFF",
                "ff..FFFFFFFFFFFQ",
                ".ffFFFFFFFFFQQQ.",
                "..ffFFFFFQQQQ...",
                "fff..ffF.QQ.....",
                "ff....ff........",
            ),
        )

    /** A gnat: a speck with wings. */
    val GNAT: Sprite =
        Sprite(
            "gnat",
            listOf(
                "S.S.",
                ".KK.",
                "....",
            ),
        )

    /** A fly: dark, silver wings, red eye. */
    val FLY: Sprite =
        Sprite(
            "fly",
            listOf(
                ".SS.SS",
                "..SSS.",
                "KKKKKE",
                ".K..K.",
            ),
        )

    /** A dragonfly: a long blue body, two pairs of wings. */
    val DRAGONFLY: Sprite =
        Sprite(
            "dragonfly",
            listOf(
                "..SS.SS...",
                "...SSS....",
                "BBBBBBBBbE",
                "...SSS....",
                "..SS.SS...",
            ),
        )

    /** A firefly: its tail glowing yellow. */
    val FIREFLY: Sprite =
        Sprite(
            "firefly",
            listOf(
                ".SS..",
                "KKKYY",
                ".K.K.",
            ),
        )

    /** A moth: soft violet wings. */
    val MOTH: Sprite =
        Sprite(
            "moth",
            listOf(
                "VV...VV",
                "VVv.vVV",
                ".vvKvv.",
                "VVv.vVV",
                "VV...VV",
            ),
        )

    /** The computer player: a screen with a smiling face. */
    val COMPUTER: Sprite =
        Sprite(
            "computer",
            listOf(
                "SSSSSSSSSS",
                "SKKKKKKKKS",
                "SKCKKKKCKS",
                "SKKKKKKKKS",
                "SKCKKKKCKS",
                "SKKCCCCKKS",
                "SKKKKKKKKS",
                "SSSSSSSSSS",
                "....SS....",
                "..SSSSSS..",
            ),
        )

    /** Aim: a slingshot (drag back to launch). */
    val SLINGSHOT: Sprite =
        Sprite(
            "slingshot",
            listOf(
                "s......s..",
                "ss....ss..",
                ".s....s...",
                ".ss..ss...",
                "..ssss....",
                "...ss.....",
                "...ss.....",
                "...ss.....",
                "...ss.....",
                "..ssss....",
            ),
        )

    /** Start: a green play arrow. */
    val PLAY: Sprite =
        Sprite(
            "play",
            listOf(
                "GG.......",
                "GGGG.....",
                "GGGGGG...",
                "GGGGGGGG.",
                "GGGGGGGGG",
                "GGGGGGGG.",
                "GGGGGG...",
                "GGGG.....",
                "GG.......",
            ),
        )

    /** The hints' and Easy mode's tapping hand: a pointing finger (its tip at the top). */
    val HAND: Sprite =
        Sprite(
            "hand",
            listOf(
                "....ss......",
                "...sWWs.....",
                "...sWWs.....",
                "...sWWs.....",
                "...sWWsss...",
                "...sWWsWWss.",
                ".sssWWsWWsWs",
                "sWWsWWWWWWWs",
                "sWWWWWWWWWWs",
                ".sWWWWWWWWWs",
                "..sWWWWWWWs.",
                "...sWWWWWWs.",
                "....sWWWWs..",
                "....ssssss..",
            ),
        )

    /** The best score's trophy. */
    val TROPHY: Sprite =
        Sprite(
            "trophy",
            listOf(
                ".YYYYYYYYYY.",
                "YYOYYYYYYOYY",
                "Y.OYYYYYYO.Y",
                "Y..OYYYYO..Y",
                ".Y.OYYYYO.Y.",
                "..YOYYYYOY..",
                "....OYYO....",
                ".....YY.....",
                ".....YY.....",
                "...OOOOOO...",
                "...YYYYYY...",
                "..OOOOOOOO..",
            ),
        )

    /** The picture of a bug of [kind]. */
    fun of(kind: BugKind): Sprite =
        when (kind) {
            BugKind.GNAT -> GNAT
            BugKind.FLY -> FLY
            BugKind.DRAGONFLY -> DRAGONFLY
            BugKind.FIREFLY -> FIREFLY
            BugKind.MOTH -> MOTH
        }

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

    val ALL: List<Sprite> =
        listOf(
            FROG,
            FROG_LEAP,
            GNAT,
            FLY,
            DRAGONFLY,
            FIREFLY,
            MOTH,
            COMPUTER,
            SLINGSHOT,
            PLAY,
            HAND,
            TROPHY,
        )
}

package org.odclcslkrpb5k.frogs.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The bugs as small models of cubes, side on with their heads at +z, wings beating (the [tick] sets
 * where in the beat): a gnat (a speck, two wings), a fly (a dark body, red eyes, silver wings), a
 * dragonfly (a long blue body, two pairs of long clear wings), a firefly (a dark head, a glowing
 * tail), a moth (a soft body, broad violet wings with yellow eyespots).
 */
object BugModels {
    /**
     * A pair of wings: [span] cubes out, [wide] along, at [along] on the body, its beat [late] (a
     * share of a beat); perhaps with an eyespot of [spot].
     */
    private class Wings(
        val span: Int,
        val wide: Int,
        val color: Char,
        val along: Float,
        val late: Float = 0f,
        val spot: Char? = null,
    )

    /**
     * A body [thick] cubes across and high, [long] long, its head [head], perhaps a glowing [tail].
     */
    private class Shape(
        val thick: Int,
        val long: Int,
        val color: Char,
        val head: Char,
        val tail: Char? = null,
        val wings: List<Wings>,
    )

    private val SHAPES: Map<BugKind, Shape> =
        mapOf(
            BugKind.GNAT to Shape(1, 1, 'K', 'K', wings = listOf(Wings(2, 1, 'S', 0f))),
            BugKind.FLY to Shape(2, 3, 'K', 'R', wings = listOf(Wings(4, 2, 'S', 0f))),
            BugKind.DRAGONFLY to
                Shape(
                    1,
                    10,
                    'B',
                    'b',
                    wings = listOf(Wings(7, 1, 'C', 2f), Wings(6, 1, 'C', 0f, late = 0.25f)),
                ),
            BugKind.FIREFLY to
                Shape(2, 4, 'K', 'K', tail = 'Y', wings = listOf(Wings(3, 2, 'S', 1f))),
            BugKind.MOTH to
                Shape(
                    2,
                    4,
                    'v',
                    'v',
                    wings = listOf(Wings(5, 4, 'V', 1f, spot = 'Y')),
                ),
        )

    fun of(kind: BugKind, tick: Long): List<Voxel> {
        val shape = SHAPES.getValue(kind)
        val beat = (tick % BEAT).toFloat() / BEAT
        return body(shape) + shape.wings.flatMap { wings(it, beat) }
    }

    private fun body(s: Shape): List<Voxel> = buildList {
        for (z in 0 until s.long) for (x in 0 until s.thick) for (y in 0 until s.thick) {
            val c =
                when {
                    z == s.long - 1 -> s.head
                    s.tail != null && z < s.long / 2 -> s.tail
                    else -> s.color
                }
            add(Voxel(x - (s.thick - 1) / 2f, y - (s.thick - 1) / 2f, z - s.long / 2f, c))
        }
    }

    /** A pair of [w] raised by the [beat] (0 to 1). */
    private fun wings(w: Wings, beat: Float): List<Voxel> {
        val lift = sin((beat + w.late) * 2 * PI.toFloat()) * SWING
        return listOf(-1f, 1f).flatMap { side ->
            (1..w.span).flatMap { r ->
                (0 until w.wide).map { k ->
                    val c =
                        if (w.spot != null && r == w.span / 2 + 1 && k == w.wide / 2) w.spot
                        else w.color
                    Voxel(
                        side * (1 + r * cos(lift)),
                        1 + r * sin(lift),
                        w.along + k - w.wide / 2f,
                        c,
                    )
                }
            }
        }
    }

    private const val BEAT = 6L
    private const val SWING = 0.8f
}

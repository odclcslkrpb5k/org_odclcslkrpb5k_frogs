package org.odclcslkrpb5k.frogs.core

/**
 * The pond, in world units: [WIDTH] across and [HEIGHT] up from the water, y growing upwards (the
 * screen flips it). Two lily pads float on the water, [LEFT] and [RIGHT], each a span of x at
 * [PAD_Y]; a frog sits on a pad's top. Bugs fly in the sky above.
 */
object Pond {
    const val WIDTH: Float = 16f
    const val HEIGHT: Float = 10f

    /** The water's surface, and the top of a lily pad, where frogs sit. */
    const val WATER_Y: Float = 1.2f
    const val PAD_Y: Float = 1.6f

    /** Each pad's middle and half its width. */
    const val PAD_HALF: Float = 2.3f
    val LEFT: Pad = Pad(4.5f)
    val RIGHT: Pad = Pad(11.5f)
    val PADS: List<Pad> = listOf(LEFT, RIGHT)

    /** Pulls a frog down, in units a second squared. */
    const val GRAVITY: Float = 18f

    /** The pad under [x], if any. */
    fun padAt(x: Float): Pad? = PADS.firstOrNull { x in it.from..it.to }

    /** The pad nearest [x]. */
    fun nearest(x: Float): Pad = PADS.minBy { kotlin.math.abs(it.middle - x) }
}

/** A lily pad: its [middle] across the pond. */
data class Pad(val middle: Float) {
    val from: Float
        get() = middle - Pond.PAD_HALF

    val to: Float
        get() = middle + Pond.PAD_HALF

    /** The other pad. */
    val other: Pad
        get() = if (this == Pond.LEFT) Pond.RIGHT else Pond.LEFT
}

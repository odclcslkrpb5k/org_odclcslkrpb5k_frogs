package org.odclcslkrpb5k.frogs.core

/** How a frog's legs are: folded under it, stretched out in a leap, tucked in for a cannonball. */
enum class Pose {
    SIT,
    LEAP,
    TUCK,
}

/**
 * A frog as a model of cubes, side on with its nose at +z, its feet at y 0, its middle at
 * [MIDDLE_Y] up: a rounded body and head, a snout, two eyes bulging up from the head (white, pupils
 * on the outer side, as a frog's look sideways), a mouth line along its side, a pale belly, and its
 * legs in a [Pose]; each kind with its own markings (the tree frog's stripe, the bullfrog's
 * mottling, the blue frog's black spots, the tomato frog's freckles, bands on the legs). Colors are
 * the palette keys F (body), f (dark), Q (belly), W and E (eyes): each kind's own colors (see
 * [Sprites.of]). Only the cubes on the surface are kept.
 */
object FrogModel {
    /** An oval shape: its middle and its half sizes. */
    private class Blob(
        val x: Float,
        val y: Float,
        val z: Float,
        val rx: Float,
        val ry: Float,
        val rz: Float,
    ) {
        fun has(px: Float, py: Float, pz: Float): Boolean {
            val dx = (px - x) / rx
            val dy = (py - y) / ry
            val dz = (pz - z) / rz
            return dx * dx + dy * dy + dz * dz <= 1f
        }
    }

    private val BODY = Blob(0f, 8f, 0f, 8f, 6f, 12f)
    private val HEAD = Blob(0f, 10f, 11f, 7f, 5f, 7f)
    private val SNOUT = Blob(0f, 8.5f, 16f, 5f, 3.5f, 3.5f)
    private val EYES =
        listOf(Blob(-5f, 14.5f, 11.5f, 3f, 3f, 3f), Blob(5f, 14.5f, 11.5f, 3f, 3f, 3f))

    /** Each pose's leg shapes, one side (mirrored for the other): thigh, shin, foot, arm, hand. */
    private val LEGS: Map<Pose, List<Blob>> =
        mapOf(
            Pose.SIT to
                listOf(
                    Blob(7.5f, 5f, -5f, 3.6f, 4f, 7f),
                    Blob(8.5f, 2.2f, -1f, 2.4f, 2f, 6.5f),
                    Blob(8.5f, 1f, 6f, 3.2f, 1f, 3.5f),
                    Blob(5.5f, 3.5f, 11f, 1.8f, 4f, 1.8f),
                    Blob(6f, 1f, 13f, 2.6f, 1f, 2.4f),
                ),
            Pose.LEAP to
                listOf(
                    Blob(6f, 7f, -15f, 3f, 3f, 7f),
                    Blob(5.5f, 7f, -24f, 2.2f, 2.2f, 6f),
                    Blob(5.5f, 7f, -32f, 3.4f, 1f, 3.6f),
                    Blob(5.5f, 5f, 17f, 1.6f, 1.6f, 4.5f),
                    Blob(5.5f, 4.5f, 22f, 2.4f, 1f, 2.2f),
                ),
            Pose.TUCK to
                listOf(
                    Blob(7f, 5f, -5f, 3.4f, 3.8f, 5.5f),
                    Blob(7f, 5f, 1f, 2.2f, 2.2f, 4.5f),
                    Blob(6.5f, 6f, 6f, 2.4f, 1.2f, 2.4f),
                    Blob(4.5f, 5.5f, 9f, 1.6f, 1.6f, 2.4f),
                    Blob(4.5f, 5f, 11.5f, 2f, 1f, 2f),
                ),
        )

    private val models = mutableMapOf<Pair<FrogKind, Pose>, List<Voxel>>()

    /**
     * Makes every frog's every pose now (before play: a first leap waiting on it stuttered);
     * returns how many cubes they have.
     */
    fun warm(): Int = FrogKind.entries.sumOf { k -> Pose.entries.sumOf { p -> of(k, p).size } }

    /** A frog of [kind] in [pose] (made once, then kept). */
    fun of(kind: FrogKind, pose: Pose): List<Voxel> =
        synchronized(models) { models.getOrPut(kind to pose) { build(kind, pose) } }

    private fun build(kind: FrogKind, pose: Pose): List<Voxel> {
        val legs =
            LEGS.getValue(pose).flatMap { b -> listOf(b, Blob(-b.x, b.y, b.z, b.rx, b.ry, b.rz)) }
        val shapes = listOf(BODY, HEAD, SNOUT) + EYES + legs
        // The grid is SCALE times finer than the shapes: each cube asks about its point in shape
        // units.
        fun inside(x: Int, y: Int, z: Int) = shapes.any { it.has(x / SCALE, y / SCALE, z / SCALE) }
        val out = mutableListOf<Voxel>()
        for (x in -REACH_X..REACH_X) for (y in 0..REACH_UP) for (z in -REACH_BACK..REACH_FRONT) {
            val surface =
                inside(x, y, z) &&
                    (!inside(x + 1, y, z) ||
                        !inside(x - 1, y, z) ||
                        !inside(x, y + 1, z) ||
                        !inside(x, y - 1, z) ||
                        !inside(x, y, z + 1) ||
                        !inside(x, y, z - 1))
            if (surface) {
                val p = Triple(x / SCALE, y / SCALE, z / SCALE)
                val c = color(kind, p, legs.any { it.has(p.first, p.second, p.third) })
                out += Voxel(x.toFloat(), y - MIDDLE_Y, z.toFloat(), c)
            }
        }
        return out
    }

    /**
     * The color at a surface cube [p] (x, y, z): eyes, mouth, belly, the kind's markings, else
     * body.
     */
    private fun color(kind: FrogKind, p: Triple<Float, Float, Float>, leg: Boolean): Char {
        val (x, y, z) = p
        val eye = EYES.firstOrNull { it.has(x, y, z) }
        return when {
            eye != null -> if (pupil(eye, x, y, z)) 'E' else 'W'
            !leg && y in MOUTH_LOW..MOUTH_HIGH && z > MOUTH_FROM -> 'f'
            !leg && y < BODY.y - BELLY_DROP -> 'Q'
            marked(kind, p, leg) -> 'f'
            else -> 'F'
        }
    }

    /** Whether ([x], [y], [z]) on [eye] is its pupil: a dot on its outer side, a little forward. */
    private fun pupil(eye: Blob, x: Float, y: Float, z: Float): Boolean =
        kotlin.math.abs(x) > kotlin.math.abs(eye.x) + eye.rx * PUPIL_OUT &&
            kotlin.math.abs(y - eye.y) < eye.ry * PUPIL_SIZE &&
            kotlin.math.abs(z - eye.z - eye.rz * PUPIL_AHEAD) < eye.rz * PUPIL_SIZE

    /** Whether the kind's markings darken [p]: stripe, mottling, spots, freckles, leg bands. */
    private fun marked(kind: FrogKind, p: Triple<Float, Float, Float>, leg: Boolean): Boolean {
        val (x, y, z) = p
        val speck = unit(x, y, z)
        val banded = kind == FrogKind.TREE || kind == FrogKind.BULL
        val band = leg && banded && (z * SCALE + BAND_SHIFT).toInt() % BAND == 0
        return band ||
            when (kind) {
                FrogKind.TREE ->
                    !leg && y in STRIPE_LOW..STRIPE_HIGH && kotlin.math.abs(x) > STRIPE_SIDE
                FrogKind.BULL -> speck < MOTTLE
                FrogKind.BLUE -> speck < SPOTS
                FrogKind.GOLDEN -> false
                FrogKind.TOMATO -> speck < FRECKLES
            }
    }

    /** A number in 0..1 for a cube, the same every time (markings that stay put). */
    private fun unit(x: Float, y: Float, z: Float): Float {
        // Spots a few cubes across: the cube's place rounded down to a coarser grid.
        val n = (x / SPOT).toInt() * MIX_X + (y / SPOT).toInt() * MIX_Y + (z / SPOT).toInt() * MIX_Z
        var h = n.toLong() * MIX
        h = h xor (h ushr SHIFT)
        return (h and MASK).toFloat() / MASK
    }

    /** How big the model is drawn in cubes (larger, finer). */
    private const val SCALE = 1.3f

    /** How high a frog's middle is (its models are laid out around it, for turning). */
    const val MIDDLE_Y: Float = 8f * SCALE

    /** A sitting frog's length in cubes, from the back of its legs to its nose. */
    const val SITTING: Float = 33f * SCALE

    private const val REACH_X = 16
    private const val REACH_UP = 25
    private const val REACH_BACK = 50
    private const val REACH_FRONT = 35
    private const val PUPIL_OUT = 0.45f
    private const val PUPIL_SIZE = 0.45f
    private const val PUPIL_AHEAD = 0.15f
    private const val MOUTH_LOW = 7.4f
    private const val MOUTH_HIGH = 8.4f
    private const val MOUTH_FROM = 10f
    private const val BELLY_DROP = 2.5f
    private const val STRIPE_LOW = 9.5f
    private const val STRIPE_HIGH = 11f
    private const val STRIPE_SIDE = 6f
    private const val MOTTLE = 0.35f
    private const val SPOTS = 0.3f
    private const val FRECKLES = 0.15f
    private const val BAND = 4
    private const val BAND_SHIFT = 30
    private const val SPOT = 2.3f
    private const val MIX_X = 73856093
    private const val MIX_Y = 19349663
    private const val MIX_Z = 83492791
    private const val MIX = -0x61C8864680B583EBL
    private const val SHIFT = 31
    private const val MASK = 0xFFFFL
}

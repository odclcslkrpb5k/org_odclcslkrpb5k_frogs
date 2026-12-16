package org.odclcslkrpb5k.frogs.core

import kotlin.math.cos
import kotlin.math.sin

/** A cube of a model: [x] across (right +), [y] up, [z] forward (the nose +), and its color key. */
data class Voxel(val x: Float, val y: Float, val z: Float, val color: Char)

/** A cube on the screen: across and up from the model's middle (in cubes), how near, its color. */
data class Placed(val x: Float, val y: Float, val near: Float, val color: Char)

/**
 * How a model is turned before the camera sees it: tumbled by [flip] (radians, about its own
 * crosswise axis, first: + tips the nose up and over backwards), rolled by [roll] (about its own
 * length), turned by [yaw] (about the upright: + swings the nose right), and seen from [pitch]
 * above (+) or below.
 */
data class View(
    val flip: Float = 0f,
    val roll: Float = 0f,
    val yaw: Float = 0f,
    val pitch: Float = 0f,
)

/** Models made of cubes, turned to a [View] and laid on the screen. */
object Voxels {
    /** [voxels] turned to [view] and laid on the screen, farthest first (so nearer ones cover). */
    fun place(voxels: List<Voxel>, view: View): List<Placed> {
        val cf = cos(view.flip)
        val sf = sin(view.flip)
        val cr = cos(view.roll)
        val sr = sin(view.roll)
        val cy = cos(view.yaw)
        val sy = sin(view.yaw)
        val cp = cos(view.pitch)
        val sp = sin(view.pitch)
        return voxels
            .map { v ->
                // Flip about x: the nose (z) goes up (y) and over.
                val y0 = v.y * cf + v.z * sf
                val z0 = v.z * cf - v.y * sf
                val x1 = v.x * cr + y0 * sr
                val y1 = y0 * cr - v.x * sr
                val x2 = x1 * cy + z0 * sy
                val z2 = z0 * cy - x1 * sy
                Placed(x2, y1 * cp + z2 * sp, y1 * sp - z2 * cp, v.color)
            }
            .sortedBy { it.near }
    }

    /** How wide [voxels] are, side to side and front to back, in cubes. */
    fun length(voxels: List<Voxel>): Float = voxels.maxOf { it.z } - voxels.minOf { it.z } + 1
}

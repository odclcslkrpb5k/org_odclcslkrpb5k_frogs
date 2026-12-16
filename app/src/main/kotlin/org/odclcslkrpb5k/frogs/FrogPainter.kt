package org.odclcslkrpb5k.frogs

import android.graphics.Canvas
import kotlin.math.PI
import org.odclcslkrpb5k.frogs.core.Doing
import org.odclcslkrpb5k.frogs.core.Frog
import org.odclcslkrpb5k.frogs.core.FrogKind
import org.odclcslkrpb5k.frogs.core.FrogModel
import org.odclcslkrpb5k.frogs.core.Pose
import org.odclcslkrpb5k.frogs.core.Sprites
import org.odclcslkrpb5k.frogs.core.Trick
import org.odclcslkrpb5k.frogs.core.View
import org.odclcslkrpb5k.frogs.core.Voxels

/**
 * A frog drawn from its model of cubes ([FrogModel]): side on, facing its way, seen a little from
 * above; legs folded sitting, stretched leaping, tucked for a cannonball; and in the air its trick,
 * turning about its middle, eased so it leaves and lands upright: a spin, a backflip, a barrel
 * roll, a double tumble, or a corkscrew.
 */
class FrogPainter(private val cubes: VoxelPainter) {
    /** Frog [f] of [kind] at [tick], drawn at [where]. */
    fun draw(canvas: Canvas, f: Frog, kind: FrogKind, tick: Long, where: Where) {
        val at = where.x to where.y
        val length = where.length
        val leaping = f.doing == Doing.LEAPING
        val pose =
            when {
                !leaping -> Pose.SIT
                f.trick == Trick.CANNONBALL -> Pose.TUCK
                else -> Pose.LEAP
            }
        val turn = if (leaping) ease(f.progress(tick)) * FULL else 0f
        val side = if (f.facing < 0) -QUARTER else QUARTER
        val view =
            when (if (leaping) f.trick else null) {
                Trick.SPIN -> View(yaw = side + turn, pitch = PITCH)
                Trick.BACKFLIP -> View(flip = turn, yaw = side, pitch = PITCH)
                Trick.BARREL -> View(roll = turn, yaw = side, pitch = PITCH)
                Trick.CANNONBALL -> View(flip = turn * 2, yaw = side, pitch = PITCH)
                Trick.CORKSCREW -> View(roll = turn, yaw = side + turn, pitch = PITCH)
                null -> View(yaw = side, pitch = PITCH)
            }
        val model = FrogModel.of(kind, pose)
        cubes.draw(
            canvas,
            Voxels.place(model, view),
            at,
            length / FrogModel.SITTING,
            Sprites.of(kind),
        )
    }

    /** A frog sitting, side on facing right (for the setup and score screens). */
    fun still(
        canvas: Canvas,
        kind: FrogKind,
        at: Pair<Float, Float>,
        length: Float,
        palette: Map<Char, Int> = Sprites.of(kind),
    ) {
        val placed = Voxels.place(FrogModel.of(kind, Pose.SIT), View(yaw = QUARTER, pitch = PITCH))
        cubes.draw(canvas, placed, at, length / FrogModel.SITTING, palette)
    }

    private companion object {
        /**
         * Slow at the start and end of the leap, quick in the middle: upright at takeoff and
         * landing.
         */
        fun ease(p: Float): Float {
            val k = ((p - EASE_FROM) / (EASE_TO - EASE_FROM)).coerceIn(0f, 1f)
            return k * k * (SMOOTH - 2 * k)
        }

        const val SMOOTH = 3f
        const val FULL = (2 * PI).toFloat()
        const val QUARTER = (PI / 2).toFloat()
        const val PITCH = 0.3f
        const val EASE_FROM = 0.08f
        const val EASE_TO = 0.88f
    }
}

/** Where a frog is drawn: its middle ([x], [y]) and [length] pixels nose to tail, sitting. */
data class Where(val x: Float, val y: Float, val length: Float)

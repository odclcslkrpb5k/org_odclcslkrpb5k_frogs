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
 * above; legs folded sitting, stretched leaping, tucked for a cannonball; and in the air turned by
 * its trick ([Frog.turn]), as the game turns it.
 */
class FrogPainter(private val cubes: VoxelPainter) {
    /** Frog [f] of [kind] at [tick], drawn at [where]. */
    fun draw(canvas: Canvas, f: Frog, kind: FrogKind, tick: Long, where: Where) {
        val pose =
            when {
                f.doing != Doing.LEAPING -> Pose.SIT
                f.trick == Trick.CANNONBALL -> Pose.TUCK
                else -> Pose.LEAP
            }
        // Turned as the game turns it (its tongue and its catching follow the same turn).
        val t = f.turn(tick)
        val side = if (f.facing < 0) -QUARTER else QUARTER
        val view = View(flip = t.flip, roll = t.roll, yaw = side + t.spin, pitch = PITCH)
        val placed = Voxels.place(FrogModel.of(kind, pose), view)
        cubes.draw(
            canvas,
            placed,
            where.x to where.y,
            where.length / FrogModel.SITTING,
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
        const val QUARTER = (PI / 2).toFloat()
        const val PITCH = 0.3f
    }
}

/** Where a frog is drawn: its middle ([x], [y]) and [length] pixels nose to tail, sitting. */
data class Where(val x: Float, val y: Float, val length: Float)

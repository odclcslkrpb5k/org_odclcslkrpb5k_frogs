package org.odclcslkrpb5k.frogs

import android.view.MotionEvent
import org.odclcslkrpb5k.frogs.core.Act
import org.odclcslkrpb5k.frogs.core.Control
import org.odclcslkrpb5k.frogs.core.Doing
import org.odclcslkrpb5k.frogs.core.Game
import org.odclcslkrpb5k.frogs.core.Pond

/**
 * Fingers on the pond, turned into acts: each finger belongs to the player whose half of the screen
 * it went down on (in a one-player game, every finger is hers). Easy: a tap leaps, or in the air
 * licks. Aim: a finger down while the frog sits starts a drag; dragging back aims (the launch goes
 * the other way, like a slingshot), and lifting it launches; a tap in the air licks.
 */
class Touches {
    private class Drag(val player: Int, val x0: Float, val y0: Float) {
        var x = x0
        var y = y0
    }

    private val drags = mutableMapOf<Int, Drag>()
    private val asked = arrayOfNulls<Act>(2)

    /** The acts asked since the last tick (one each), cleared as they are taken. */
    fun take(): List<Act?> = asked.toList().also { asked.fill(null) }

    /** The launches being aimed now, for the dotted arcs. */
    fun aiming(width: Float): List<Aiming> =
        drags.values.mapNotNull { d ->
            launch(d, width)?.let { (vx, vy) -> Aiming(d.player, vx, vy) }
        }

    fun clear() {
        drags.clear()
        asked.fill(null)
    }

    fun on(event: MotionEvent, g: Game, width: Float) {
        val i = event.actionIndex
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_POINTER_DOWN ->
                down(event.getPointerId(i), event.getX(i), event.getY(i), g, width)
            MotionEvent.ACTION_MOVE ->
                for (p in 0 until event.pointerCount) {
                    drags[event.getPointerId(p)]?.let { d ->
                        d.x = event.getX(p)
                        d.y = event.getY(p)
                    }
                }
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_POINTER_UP -> up(event.getPointerId(i), width)
            MotionEvent.ACTION_CANCEL -> drags.clear()
            else -> Unit
        }
    }

    private fun down(id: Int, x: Float, y: Float, g: Game, width: Float) {
        val two = g.players.none { it.computer }
        val p = if (two && x >= width / 2) 1 else 0
        val sitting = g.frogs[p].doing == Doing.SITTING
        when {
            g.players[p].control == Control.EASY -> asked[p] = if (sitting) Act.Leap else Act.Lick
            sitting -> drags[id] = Drag(p, x, y)
            else -> asked[p] = Act.Lick
        }
    }

    private fun up(id: Int, width: Float) {
        val d = drags.remove(id) ?: return
        val (vx, vy) = launch(d, width) ?: return
        asked[d.player] = Act.Launch(vx, vy)
    }

    /** The launch a drag would make: back and down launches forward and up. Too short: none. */
    private fun launch(d: Drag, width: Float): Pair<Float, Float>? {
        val unit = width / Pond.WIDTH
        val dx = (d.x - d.x0) / unit
        val dy = (d.y - d.y0) / unit
        if (dx * dx + dy * dy < LEAST * LEAST) return null
        return -dx * GAIN to dy * GAIN
    }

    private companion object {
        /** The shortest drag that aims (world units), and launch speed per unit of drag. */
        const val LEAST = 0.3f
        const val GAIN = 6f
    }
}

package org.odclcslkrpb5k.frogs

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.PI
import kotlin.math.sin
import org.odclcslkrpb5k.frogs.core.Bug
import org.odclcslkrpb5k.frogs.core.BugKind
import org.odclcslkrpb5k.frogs.core.BugModels
import org.odclcslkrpb5k.frogs.core.Doing
import org.odclcslkrpb5k.frogs.core.Frog
import org.odclcslkrpb5k.frogs.core.FrogKind
import org.odclcslkrpb5k.frogs.core.Game
import org.odclcslkrpb5k.frogs.core.Hint
import org.odclcslkrpb5k.frogs.core.Jumping
import org.odclcslkrpb5k.frogs.core.Pond
import org.odclcslkrpb5k.frogs.core.View
import org.odclcslkrpb5k.frogs.core.Voxels

/** Where a player is aiming: their frog's index and the launch they would make now. */
data class Aiming(val player: Int, val vx: Float, val vy: Float)

/**
 * The play over the swamp: the bugs (models of cubes, wings beating, fireflies glowing), each frog
 * (see [FrogPainter]) with its tongue, the dotted arc of a launch being aimed, and the ghost hand
 * showing a player what to do. No score and no clock: the light is the clock.
 */
class PlayPainter(
    private val art: Art,
    private val frogs: FrogPainter,
    private val cubes: VoxelPainter,
    private val icons: Icons,
) {
    private val ripple = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val tongue =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TONGUE
            strokeCap = Paint.Cap.ROUND
        }

    fun draw(canvas: Canvas, g: Game, aiming: List<Aiming>, hints: List<Hint?>) {
        val unit = canvas.width / Pond.WIDTH
        for (b in g.bugs) bug(canvas, g, b, unit)
        g.frogs.forEachIndexed { i, f -> frog(canvas, g, f, g.players[i].kind, unit) }
        for (a in aiming) arc(canvas, g.frogs[a.player], a, unit)
        hints.forEachIndexed { i, h -> if (h != null) hint(canvas, g, i, h, unit) }
    }

    private fun sy(canvas: Canvas, y: Float, unit: Float) = canvas.height - y * unit

    private fun bug(canvas: Canvas, g: Game, b: Bug, unit: Float) {
        var x = b.x * unit
        var y = sy(canvas, b.y, unit)
        var scale = 1f
        val caught = b.caughtAt
        if (caught != null) {
            // Pulled in to the catcher's mouth, shrinking.
            val f = g.frogs[b.caughtBy]
            val k = ((g.tick - caught).toFloat() / Bug.SWALLOW_TICKS).coerceIn(0f, 1f)
            x += (f.mouthX * unit - x) * k
            y += (sy(canvas, f.mouthY, unit) - y) * k
            scale = 1 - k
        }
        if (b.kind == BugKind.FIREFLY) {
            val glow = (sin(g.tick * GLOW_SPEED + b.born) + 1) / 2
            art.fill.color = ((GLOW_LOW + glow * GLOW_MORE).toInt() shl ALPHA) or GLOW
            canvas.drawCircle(x, y, unit * GLOW_SIZE * scale, art.fill)
        }
        val side = if (b.vx < 0) -QUARTER else QUARTER
        val placed =
            Voxels.place(BugModels.of(b.kind, g.tick + b.born), View(yaw = side, pitch = BUG_PITCH))
        cubes.draw(canvas, placed, x to y, unit * BUG_CUBE * scale)
    }

    private fun frog(canvas: Canvas, g: Game, f: Frog, kind: FrogKind, unit: Float) {
        val length = unit * kind.length
        val x = f.x * unit
        val swimming = f.doing == Doing.SWIMMING
        // Swimming, it floats half in the water, drawn whole (clipped, the shore seemed to cut it).
        val middle = sy(canvas, if (swimming) Pond.WATER_Y else f.middleY, unit)
        frogs.draw(canvas, f, kind, g.tick, Where(x, middle, length))
        if (swimming) {
            val water = sy(canvas, Pond.WATER_Y, unit)
            art.fill.color = WATER
            canvas.drawRect(x - length, water, x + length, water + length * SUBMERGED, art.fill)
            val ring = ((g.tick - f.splashAt) % RIPPLE_TICKS).toFloat() / RIPPLE_TICKS
            ripple.color = ((((1 - ring) * RIPPLE_ALPHA).toInt()) shl ALPHA) or RIPPLE
            ripple.strokeWidth = unit * RIPPLE_WIDTH
            val r = length * (RIPPLE_LEAST + ring)
            canvas.drawOval(x - r, water - r * FLAT, x + r, water + r * FLAT, ripple)
        }
        val reach = f.tongue(g.tick)
        if (reach > 0f) {
            // The tongue from the mouth, the way the frog's nose points (it turns with the frog).
            tongue.strokeWidth = unit * TONGUE_WIDTH
            val (mx, my) = f.mouth(g.tick)
            val (wx, wy) = f.tongueWay(g.tick)
            val sx = mx * unit
            val sy = sy(canvas, my, unit)
            canvas.drawLine(sx, sy, sx + wx * reach * unit, sy - wy * reach * unit, tongue)
        }
    }

    /** The dots of the flight a launch would make. */
    private fun arc(canvas: Canvas, f: Frog, a: Aiming, unit: Float) {
        art.fill.color = DOT
        for ((x, y) in Jumping.path(f, a.vx, a.vy, DOTS, DOT_EVERY)) {
            canvas.drawCircle(x * unit, sy(canvas, y, unit), unit * DOT_SIZE, art.fill)
        }
    }

    /**
     * The ghost hand for player [p]: tapping near their sitting frog (tap to leap), drawing back
     * from it (drag to aim), or tapping as it flies (tap to lick).
     */
    private fun hint(canvas: Canvas, g: Game, p: Int, h: Hint, unit: Float) {
        val f = g.frogs[p]
        val k = (g.tick % HINT_CYCLE).toFloat() / HINT_CYCLE
        val fx = f.x * unit
        val fy = sy(canvas, f.y, unit)
        val away = if (f.x < Pond.WIDTH / 2) -1f else 1f
        val (x, y) =
            when (h) {
                Hint.TAP,
                Hint.LICK -> (fx + away * unit * TAP_SIDE) to (fy - unit * TAP_UP)
                Hint.DRAG -> (fx + away * unit * DRAG_BACK * k) to (fy + unit * DRAG_DOWN * k)
            }
        val press = if (h != Hint.DRAG && k in PRESS_FROM..PRESS_TO) PRESS else 1f
        icons.hand(canvas, x, y, unit * HAND * press, GHOST_ALPHA)
    }

    private companion object {
        const val QUARTER = (PI / 2).toFloat()
        const val SUBMERGED = 0.18f
        const val WATER = 0x992F6FB0.toInt()
        const val RIPPLE_TICKS = 50L
        const val RIPPLE_ALPHA = 180
        const val RIPPLE = 0xDCEBFA
        const val RIPPLE_WIDTH = 0.03f
        const val RIPPLE_LEAST = 0.6f
        const val FLAT = 0.25f
        const val TONGUE_WIDTH = 0.1f
        const val TONGUE = 0xFFF06292.toInt()
        const val BUG_CUBE = 0.05f
        const val BUG_PITCH = 0.4f
        const val GLOW_SPEED = 0.15f
        const val GLOW_LOW = 40f
        const val GLOW_MORE = 120f
        const val GLOW_SIZE = 0.45f
        const val GLOW = 0xFFF176
        const val DOTS = 14
        const val DOT_EVERY = 5
        const val DOT_SIZE = 0.07f
        const val DOT = 0xCCFFFFFF.toInt()
        const val HINT_CYCLE = 80L
        const val TAP_SIDE = 1.2f
        const val TAP_UP = 0.6f
        const val DRAG_BACK = 1.8f
        const val DRAG_DOWN = 0.9f
        const val PRESS_FROM = 0.4f
        const val PRESS_TO = 0.6f
        const val PRESS = 0.85f
        const val HAND = 1.1f
        const val GHOST_ALPHA = 200
        const val ALPHA = 24
    }
}

package org.odclcslkrpb5k.frogs

import android.graphics.Canvas
import android.graphics.Paint
import androidx.core.graphics.withSave
import kotlin.math.sin
import org.odclcslkrpb5k.frogs.core.Bug
import org.odclcslkrpb5k.frogs.core.BugKind
import org.odclcslkrpb5k.frogs.core.Doing
import org.odclcslkrpb5k.frogs.core.Frog
import org.odclcslkrpb5k.frogs.core.FrogKind
import org.odclcslkrpb5k.frogs.core.Game
import org.odclcslkrpb5k.frogs.core.Hint
import org.odclcslkrpb5k.frogs.core.Jumping
import org.odclcslkrpb5k.frogs.core.Pond
import org.odclcslkrpb5k.frogs.core.Sprites

/** Where a player is aiming: their frog's index and the launch they would make now. */
data class Aiming(val player: Int, val vx: Float, val vy: Float)

/**
 * The play over the swamp: the bugs (fireflies glowing), each frog (its own colors and size, its
 * leap stretched out, half under the water while swimming, facing its way) with its tongue, the
 * dotted arc of a launch being aimed, and the ghost hand showing a player what to do. No score and
 * no clock: the light is the clock.
 */
class PlayPainter(private val art: Art) {
    private val tongue =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TONGUE
            strokeCap = Paint.Cap.ROUND
        }
    private val hand = art.bitmap(Sprites.HAND, GHOST)

    fun draw(canvas: Canvas, g: Game, aiming: List<Aiming>, hints: List<Hint?>) {
        val unit = canvas.width / Pond.WIDTH
        for (b in g.bugs) bug(canvas, g, b, unit)
        g.frogs.forEachIndexed { i, f -> frog(canvas, g, f, g.players[i].kind, unit) }
        for (a in aiming) arc(canvas, g.frogs[a.player], a, unit)
        hints.forEachIndexed { i, h -> if (h != null) hint(canvas, g, i, h, unit) }
    }

    private fun sx(x: Float, unit: Float) = x * unit

    private fun sy(canvas: Canvas, y: Float, unit: Float) = canvas.height - y * unit

    private fun bug(canvas: Canvas, g: Game, b: Bug, unit: Float) {
        var x = sx(b.x, unit)
        var y = sy(canvas, b.y, unit)
        var scale = 1f
        val caught = b.caughtAt
        if (caught != null) {
            // Pulled in to the catcher's mouth, shrinking.
            val f = g.frogs[b.caughtBy]
            val k = ((g.tick - caught).toFloat() / Bug.SWALLOW_TICKS).coerceIn(0f, 1f)
            x += (sx(f.mouthX, unit) - x) * k
            y += (sy(canvas, f.mouthY, unit) - y) * k
            scale = 1 - k
        }
        if (b.kind == BugKind.FIREFLY) {
            val glow = (sin(g.tick * GLOW_SPEED + b.born) + 1) / 2
            art.fill.color = ((GLOW_LOW + glow * GLOW_MORE).toInt() shl ALPHA) or GLOW
            canvas.drawCircle(x, y, unit * GLOW_SIZE * scale, art.fill)
        }
        val sprite = Sprites.of(b.kind)
        art.draw(canvas, sprite, x, y, sprite.width * BUG_PIXEL * scale)
    }

    private fun frog(canvas: Canvas, g: Game, f: Frog, kind: FrogKind, unit: Float) {
        val width = unit * FROG_W * size(kind)
        val sprite = if (f.doing == Doing.LEAPING) Sprites.FROG_LEAP else Sprites.FROG
        val bmp = art.bitmap(sprite, Sprites.of(kind))
        val h = width * bmp.height / bmp.width
        val x = sx(f.x, unit)
        val feet = sy(canvas, f.y, unit)
        canvas.withSave {
            if (f.doing == Doing.SWIMMING) {
                // Only its head above the water.
                clipRect(0f, 0f, canvas.width.toFloat(), feet - h * SWIM_SHOW)
                translate(0f, h * SWIM_SINK)
            }
            if (f.facing < 0) scale(-1f, 1f, x, feet)
            art.drawIn(this, bmp, x, feet - h / 2, width)
        }
        val reach = f.tongue(g.tick)
        if (reach > 0f) {
            tongue.strokeWidth = unit * TONGUE_WIDTH
            val mx = sx(f.mouthX, unit)
            val my = sy(canvas, f.mouthY, unit)
            canvas.drawLine(mx, my, mx + f.facing * reach * unit, my, tongue)
        }
    }

    /** The dots of the flight a launch would make. */
    private fun arc(canvas: Canvas, f: Frog, a: Aiming, unit: Float) {
        art.fill.color = DOT
        for ((x, y) in Jumping.path(f, a.vx, a.vy, DOTS, DOT_EVERY)) {
            canvas.drawCircle(sx(x, unit), sy(canvas, y, unit), unit * DOT_SIZE, art.fill)
        }
    }

    /**
     * The ghost hand for player [p]: tapping near their sitting frog (tap to leap), drawing back
     * from it (drag to aim), or tapping as it flies (tap to lick).
     */
    private fun hint(canvas: Canvas, g: Game, p: Int, h: Hint, unit: Float) {
        val f = g.frogs[p]
        val k = (g.tick % HINT_CYCLE).toFloat() / HINT_CYCLE
        val fx = sx(f.x, unit)
        val fy = sy(canvas, f.y, unit)
        val away = if (f.x < Pond.WIDTH / 2) -1f else 1f
        val (x, y) =
            when (h) {
                Hint.TAP,
                Hint.LICK -> (fx + away * unit * TAP_SIDE) to (fy - unit * TAP_UP)
                Hint.DRAG -> (fx + away * unit * DRAG_BACK * k) to (fy + unit * DRAG_DOWN * k)
            }
        val press = if (h != Hint.DRAG && k in PRESS_FROM..PRESS_TO) PRESS else 1f
        val size = unit * HAND * press
        art.drawIn(canvas, hand, x + size * TIP, y + size, size * hand.width / hand.height)
    }

    private companion object {
        /** How big a frog of [kind] looks: bigger leapers are bigger frogs. */
        fun size(kind: FrogKind) = SIZE_LEAST + (kind.jump - JUMP_LEAST) * SIZE_PER_JUMP

        val GHOST: Map<Char, Int> =
            Sprites.PALETTE.mapValues { (c, v) -> if (c == '.') v else (v and RGB) or SEE_THROUGH }

        const val FROG_W = 1.3f
        const val SIZE_LEAST = 0.85f
        const val JUMP_LEAST = 4f
        const val SIZE_PER_JUMP = 0.17f
        const val SWIM_SHOW = 0.45f
        const val SWIM_SINK = 0.35f
        const val TONGUE_WIDTH = 0.12f
        const val TONGUE = 0xFFF06292.toInt()
        const val BUG_PIXEL = 9f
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
        const val HAND = 1.3f
        const val TIP = 0.08f
        const val RGB = 0x00FFFFFF
        const val SEE_THROUGH = -0x34000000
        const val ALPHA = 24
    }
}

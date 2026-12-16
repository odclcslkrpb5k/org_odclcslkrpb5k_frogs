package org.odclcslkrpb5k.frogs

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import org.odclcslkrpb5k.frogs.core.Control
import org.odclcslkrpb5k.frogs.core.FrogKind
import org.odclcslkrpb5k.frogs.core.Game
import org.odclcslkrpb5k.frogs.core.Setup
import org.odclcslkrpb5k.frogs.core.Sprites

/** What a tap on the setup or score screen chose. */
sealed interface Choice {
    data class Players(val two: Boolean) : Choice

    data class Frog(val player: Int, val kind: FrogKind) : Choice

    data class Mode(val player: Int, val control: Control) : Choice

    /** The play button (setup), or New Game (scores). */
    data object Go : Choice
}

/**
 * Where everything is on the setup and score screens of a [w] by [h] screen, shared by drawing and
 * tapping so the two always agree. Setup: at the top, one player (a frog and the computer) or two
 * (two frogs); each half, a player's five frogs in a row and below them their way of playing (a
 * tapping finger for Easy, a slingshot for Aim; for the computer, its face); the play button in the
 * middle at the bottom. Scores: New Game in the same place.
 */
class MenuLayout(private val w: Float, private val h: Float) {
    fun players(two: Boolean): RectF {
        val cx = w / 2 + (if (two) 1 else -1) * h * TOGGLE_W * HALF_GAP
        return box(cx, h * TOGGLE_Y, h * TOGGLE_W, h * TOGGLE_H)
    }

    fun frog(player: Int, kind: FrogKind): RectF {
        val half = w / 2
        val step = half / (FrogKind.entries.size + 1)
        val cx = player * half + step * (kind.ordinal + 1)
        return box(cx, h * FROGS_Y, step * CHOICE, step * CHOICE)
    }

    fun mode(player: Int, control: Control): RectF {
        val cx = w / 4 + player * w / 2 + (if (control == Control.AIM) 1 else -1) * h * MODE_GAP
        return box(cx, h * MODE_Y, h * MODE_SIZE, h * MODE_SIZE)
    }

    val go: RectF
        get() = box(w / 2, h * GO_Y, h * GO_SIZE, h * GO_SIZE)

    /** What a tap at ([x], [y]) on the setup screen chooses, if anything. */
    fun setupTap(x: Float, y: Float, setup: Setup): Choice? =
        targets(setup).firstOrNull { it.first.contains(x, y) }?.second

    /** Everything tappable on the setup screen, and what it chooses. */
    private fun targets(setup: Setup): List<Pair<RectF, Choice>> = buildList {
        add(go to Choice.Go)
        for (two in listOf(false, true)) add(players(two) to Choice.Players(two))
        for (p in 0..1) {
            for (k in FrogKind.entries) add(frog(p, k) to Choice.Frog(p, k))
            if (p == 0 || setup.two) for (c in Control.entries) add(mode(p, c) to Choice.Mode(p, c))
        }
    }

    private fun box(cx: Float, cy: Float, bw: Float, bh: Float) =
        RectF(cx - bw / 2, cy - bh / 2, cx + bw / 2, cy + bh / 2)

    private companion object {
        const val TOGGLE_Y = 0.12f
        const val TOGGLE_W = 0.3f
        const val TOGGLE_H = 0.16f
        const val HALF_GAP = 0.6f
        const val FROGS_Y = 0.45f
        const val CHOICE = 0.9f
        const val MODE_Y = 0.68f
        const val MODE_SIZE = 0.15f
        const val MODE_GAP = 0.1f
        const val GO_Y = 0.86f
        const val GO_SIZE = 0.18f
    }
}

/** Draws the setup screen and the score screen (see [MenuLayout]). */
class MenuPainter(private val art: Art) {
    private val frame =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = WHITE
        }

    fun setup(canvas: Canvas, s: Setup) {
        val w = canvas.width.toFloat()
        val h = canvas.height.toFloat()
        val l = MenuLayout(w, h)
        art.fill.color = SHADE
        canvas.drawRect(0f, 0f, w, h, art.fill)
        frame.strokeWidth = h * FRAME
        toggles(canvas, l, s)
        for (p in 0..1) panel(canvas, l, s, p)
        val go = l.go
        art.draw(
            canvas,
            Sprites.PLAY,
            go.centerX() + go.width() * PLAY_NUDGE,
            go.centerY(),
            go.width() * PLAY_IN,
        )
    }

    /** One player (her frog and the computer) or two (two frogs). */
    private fun toggles(canvas: Canvas, l: MenuLayout, s: Setup) {
        for (two in listOf(false, true)) {
            val r = l.players(two)
            button(canvas, r, s.two == two)
            val icon = r.height() * ICON
            val first = art.bitmap(Sprites.FROG, Sprites.of(s.kinds[0]))
            art.drawIn(canvas, first, r.centerX() - icon * HALF, r.centerY(), icon)
            if (two) {
                val second = art.bitmap(Sprites.FROG, Sprites.of(s.kinds[1]))
                art.drawIn(canvas, second, r.centerX() + icon * HALF, r.centerY(), icon)
            } else {
                art.draw(
                    canvas,
                    Sprites.COMPUTER,
                    r.centerX() + icon * HALF,
                    r.centerY(),
                    icon * COMPUTER_SMALL,
                )
            }
        }
    }

    /** Player [p]'s half: their frogs (the other's greyed), and Easy or Aim (or the computer). */
    private fun panel(canvas: Canvas, l: MenuLayout, s: Setup, p: Int) {
        for (k in FrogKind.entries) {
            val r = l.frog(p, k)
            if (s.kinds[p] == k) button(canvas, r, true)
            val palette = if (s.kinds[1 - p] == k) TAKEN else Sprites.of(k)
            art.drawIn(
                canvas,
                art.bitmap(Sprites.FROG, palette),
                r.centerX(),
                r.centerY(),
                r.width() * FROG_IN,
            )
        }
        if (p == 1 && !s.two) {
            val r = l.mode(1, Control.EASY).apply { union(l.mode(1, Control.AIM)) }
            art.draw(canvas, Sprites.COMPUTER, r.centerX(), r.centerY(), r.height())
            return
        }
        for (c in Control.entries) {
            val r = l.mode(p, c)
            button(canvas, r, s.controls[p] == c)
            val icon = if (c == Control.EASY) Sprites.HAND else Sprites.SLINGSHOT
            art.draw(canvas, icon, r.centerX(), r.centerY(), r.width() * MODE_IN)
        }
    }

    /** The scores after nightfall: each frog over its score, the best with its trophy, New Game. */
    fun ended(canvas: Canvas, g: Game, best: Int, beaten: Boolean) {
        val w = canvas.width.toFloat()
        val h = canvas.height.toFloat()
        canvas.drawColor(NIGHT)
        art.stars(canvas, 0f, 0f)
        art.text.textSize = h * SCORE_TEXT
        art.text.textAlign = Paint.Align.CENTER
        g.players.forEachIndexed { i, p ->
            val cx = w * (if (g.players.size == 1) HALF else SCORE_X[i])
            art.drawIn(
                canvas,
                art.bitmap(Sprites.FROG, Sprites.of(p.kind)),
                cx,
                h * FROG_Y,
                h * FROG_BIG,
            )
            if (p.computer)
                art.draw(
                    canvas,
                    Sprites.COMPUTER,
                    cx + h * FROG_BIG * HALF,
                    h * COMPUTER_Y,
                    h * COMPUTER_W,
                )
            art.text.color = WHITE
            canvas.drawText("${g.scores[i]}", cx, h * SCORE_Y, art.text)
        }
        art.text.textSize = h * BEST_TEXT
        art.text.color = GOLD
        canvas.drawText("$best", w / 2 + h * BEST_SHIFT, h * BEST_Y, art.text)
        val bounce =
            if (beaten)
                kotlin.math.abs(kotlin.math.sin(System.nanoTime() * BOUNCE)).toFloat() *
                    h *
                    BOUNCE_UP
            else 0f
        art.draw(
            canvas,
            Sprites.TROPHY,
            w / 2 - h * BEST_SHIFT,
            h * TROPHY_Y - bounce,
            h * TROPHY_W,
        )
        art.text.textAlign = Paint.Align.LEFT
        val go = MenuLayout(w, h).go
        art.draw(
            canvas,
            Sprites.PLAY,
            go.centerX() + go.width() * PLAY_NUDGE,
            go.centerY(),
            go.width() * PLAY_IN,
        )
    }

    private fun button(canvas: Canvas, r: RectF, on: Boolean) {
        art.fill.color = if (on) ON else OFF
        canvas.drawRoundRect(r, r.height() * ROUND, r.height() * ROUND, art.fill)
        if (on) canvas.drawRoundRect(r, r.height() * ROUND, r.height() * ROUND, frame)
    }

    private companion object {
        /** A frog the other player has: greyed out. */
        val TAKEN: Map<Char, Int> =
            Sprites.PALETTE +
                mapOf(
                    'F' to 0xFF555555.toInt(),
                    'f' to 0xFF333333.toInt(),
                    'Q' to 0xFF777777.toInt(),
                )
        val SCORE_X = floatArrayOf(0.3f, 0.7f)
        const val HALF = 0.5f
        const val ICON = 0.6f
        const val COMPUTER_SMALL = 0.8f
        const val FROG_IN = 0.8f
        const val MODE_IN = 0.6f
        const val PLAY_IN = 0.7f
        const val PLAY_NUDGE = 0.05f
        const val FRAME = 0.006f
        const val ROUND = 0.2f
        const val SCORE_TEXT = 0.16f
        const val FROG_Y = 0.32f
        const val FROG_BIG = 0.25f
        const val COMPUTER_Y = 0.2f
        const val COMPUTER_W = 0.1f
        const val SCORE_Y = 0.62f
        const val BEST_TEXT = 0.07f
        const val BEST_SHIFT = 0.06f
        const val BEST_Y = 0.1f
        const val TROPHY_Y = 0.075f
        const val TROPHY_W = 0.07f
        const val BOUNCE = 8e-9
        const val BOUNCE_UP = 0.02f
        const val SHADE = 0x99000000.toInt()
        const val ON = 0x66FFFFFF
        const val OFF = 0x33FFFFFF
        const val WHITE = 0xFFFFFFFF.toInt()
        const val GOLD = 0xFFFFD54F.toInt()
        const val NIGHT = 0xFF05051A.toInt()
    }
}

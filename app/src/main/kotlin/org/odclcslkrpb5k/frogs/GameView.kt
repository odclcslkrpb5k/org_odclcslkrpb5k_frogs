package org.odclcslkrpb5k.frogs

import android.content.Context
import android.graphics.Canvas
import android.view.Choreographer
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import org.odclcslkrpb5k.frogs.adapters.Speaker
import org.odclcslkrpb5k.frogs.core.Day
import org.odclcslkrpb5k.frogs.core.Game
import org.odclcslkrpb5k.frogs.core.Screen
import org.odclcslkrpb5k.frogs.core.Session
import org.odclcslkrpb5k.frogs.core.Setup
import org.odclcslkrpb5k.frogs.core.Tones

/**
 * The game's screen. Each display frame (Choreographer) runs as many fixed ticks as the time since
 * the last frame holds, then draws once. The game is a core [Session]: it lives there, never in a
 * copy here. Setup: taps choose (see [MenuLayout]); play: fingers on each player's half (see
 * [Touches]); scores: New Game.
 */
class GameView(context: Context) :
    SurfaceView(context), SurfaceHolder.Callback, Choreographer.FrameCallback {
    private val art = Art()
    private val swamp = SwampPainter(art)
    private val cubes = VoxelPainter(art)
    private val frogs = FrogPainter(cubes)
    private val icons = Icons()
    private val play = PlayPainter(art, frogs, cubes, icons)
    private val menu = MenuPainter(art, frogs, icons)
    private val touches = Touches()
    private val speaker = Speaker()

    /** Behind the setup screen: a still swamp at noon. */
    private val backdrop =
        Game.start(BACKDROP, Setup().players).copy(tick = (Day.TICKS * NOON).toLong())
    private var surface = false
    private var running = false
    private var lastNanos = 0L
    private var owed = 0L

    /** The game being played; set before the view is resumed. */
    var session: Session? = null

    /** The best score so far, and the best before this game; [onEnded] hears each game's end. */
    var best: Int = 0
    var bestBefore: Int = 0
    var onEnded: () -> Unit = {}

    init {
        holder.addCallback(this)
    }

    fun resume() {
        running = true
        lastNanos = 0L
        if (surface) schedule()
    }

    fun pause() {
        running = false
        touches.clear()
        Choreographer.getInstance().removeFrameCallback(this)
    }

    private fun schedule() {
        Choreographer.getInstance().removeFrameCallback(this)
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        surface = true
        if (running) schedule()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        surface = false
        Choreographer.getInstance().removeFrameCallback(this)
    }

    override fun doFrame(frameTimeNanos: Long) {
        val s = session
        if (!running || !surface || s == null) return
        val elapsed = if (lastNanos == 0L) 0L else frameTimeNanos - lastNanos
        lastNanos = frameTimeNanos
        owed = (owed + elapsed).coerceAtMost(MAX_OWED_NANOS)
        while (owed >= TICK_NANOS) {
            owed -= TICK_NANOS
            val wasPlaying = s.screen is Screen.Playing
            s.step(touches.take()) { speaker.play(it) }
            if (wasPlaying && s.screen is Screen.Ended) ended(s)
        }
        val canvas = holder.lockHardwareCanvas()
        if (canvas != null) {
            paint(canvas, s)
            holder.unlockCanvasAndPost(canvas)
        }
        schedule()
    }

    private fun ended(s: Session) {
        val game = (s.screen as? Screen.Ended)?.game ?: return
        best = maxOf(best, game.scores.max())
        onEnded()
    }

    private fun paint(canvas: Canvas, s: Session) {
        when (val screen = s.screen) {
            Screen.Setup -> {
                swamp.draw(canvas, backdrop)
                menu.setup(canvas, s.setup)
            }
            is Screen.Playing -> {
                swamp.draw(canvas, screen.game)
                val hints = screen.game.players.indices.map { s.hint(it) }
                play.draw(canvas, screen.game, touches.aiming(width.toFloat()), hints)
            }
            is Screen.Ended -> menu.ended(canvas, screen.game, best, best > bestBefore)
        }
    }

    /** The view is gone for good: its sounds are let go. */
    fun release() = speaker.release()

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val s = session ?: return true
        when (val screen = s.screen) {
            is Screen.Playing -> touches.on(event, screen.game, width.toFloat())
            Screen.Setup -> if (event.actionMasked == MotionEvent.ACTION_UP) setupTap(s, event)
            is Screen.Ended ->
                if (event.actionMasked == MotionEvent.ACTION_UP) {
                    val go = MenuLayout(width.toFloat(), height.toFloat()).go
                    if (go.contains(event.x, event.y)) {
                        bestBefore = best
                        s.again()
                        speaker.play(Tones.PICK)
                    }
                }
        }
        if (event.actionMasked == MotionEvent.ACTION_UP) performClick()
        return true
    }

    private fun setupTap(s: Session, event: MotionEvent) {
        val choice =
            MenuLayout(width.toFloat(), height.toFloat()).setupTap(event.x, event.y, s.setup)
                ?: return
        when (choice) {
            is Choice.Players -> s.players(choice.two)
            is Choice.Frog -> s.choose(choice.player, choice.kind)
            is Choice.Mode -> s.control(choice.player, choice.control)
            Choice.Go -> {
                s.start()
                speaker.play(Tones.BEGIN)
                return
            }
        }
        speaker.play(Tones.PICK)
    }

    override fun performClick(): Boolean = super.performClick()

    companion object {
        private const val BACKDROP = 7L
        private const val NOON = 0.4f
        private const val NANOS_PER_SECOND = 1e9
        private const val TICK_NANOS = (NANOS_PER_SECOND / 60).toLong()
        private const val MAX_OWED_NANOS = TICK_NANOS * 6
    }
}

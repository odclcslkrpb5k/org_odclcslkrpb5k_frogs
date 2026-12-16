package org.odclcslkrpb5k.frogs.core

import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The flying things a frog catches: how fast each flies ([speed], units a second), how much it
 * wanders up and down ([wander]), how often it turns back ([turns], a second), and its [points]
 * (the harder to catch, the more). Append only.
 */
enum class BugKind(val speed: Float, val wander: Float, val turns: Float, val points: Int) {
    /** Tiny and slow, in clouds at dawn. */
    GNAT(GNAT_SPEED, GNAT_WANDER, GNAT_TURNS, GNAT_POINTS),

    /** The common fly, all day. */
    FLY(FLY_SPEED, FLY_WANDER, FLY_TURNS, FLY_POINTS),

    /** Quick and darting, at midday. */
    DRAGONFLY(DRAGONFLY_SPEED, DRAGONFLY_WANDER, DRAGONFLY_TURNS, DRAGONFLY_POINTS),

    /** Glowing at dusk: easy to see as the light fails. */
    FIREFLY(FIREFLY_SPEED, FIREFLY_WANDER, FIREFLY_TURNS, FIREFLY_POINTS),

    /** Fluttering in the evening. */
    MOTH(MOTH_SPEED, MOTH_WANDER, MOTH_TURNS, MOTH_POINTS),
}

private const val GNAT_SPEED = 1.2f
private const val GNAT_WANDER = 0.6f
private const val GNAT_TURNS = 0.25f
private const val GNAT_POINTS = 10
private const val FLY_SPEED = 2.0f
private const val FLY_WANDER = 0.9f
private const val FLY_TURNS = 0.15f
private const val FLY_POINTS = 20
private const val DRAGONFLY_SPEED = 3.6f
private const val DRAGONFLY_WANDER = 1.3f
private const val DRAGONFLY_TURNS = 0.3f
private const val DRAGONFLY_POINTS = 50
private const val FIREFLY_SPEED = 1.4f
private const val FIREFLY_WANDER = 1.0f
private const val FIREFLY_TURNS = 0.2f
private const val FIREFLY_POINTS = 30
private const val MOTH_SPEED = 1.8f
private const val MOTH_WANDER = 1.4f
private const val MOTH_TURNS = 0.2f
private const val MOTH_POINTS = 30

/**
 * A bug: its [kind], where it is ([x], [y]), its velocity ([vx], [vy]), the height it cruises at
 * ([lane]), when it came ([born]), and when a tongue caught it ([caughtAt], or null).
 */
data class Bug(
    val kind: BugKind,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float = 0f,
    val lane: Float = y,
    val born: Long = 0,
    val caughtAt: Long? = null,
    /** Who caught it (a player's index), or -1. */
    val caughtBy: Int = -1,
) {
    val flying: Boolean
        get() = caughtAt == null

    /**
     * One tick on: cruising across, wandering about its lane, turning back now and then ([turn]),
     * and darting away from any frog nearer than that frog's shy distance (bright frogs, sooner).
     */
    fun step(tick: Long, frogs: List<Frog>, turn: Boolean): Bug {
        if (!flying) return this
        val age = (tick - born) * Game.DT
        var nvx = if (turn) -vx else vx
        val cruise = kind.speed * if (nvx < 0) -1 else 1
        val target = lane + sin(age * WANDER_SPEED + lane) * kind.wander
        var nvy = (target - y) * SETTLE
        for (f in frogs) {
            val dx = x - f.mouthX
            val dy = y - f.mouthY
            val d = sqrt(dx * dx + dy * dy)
            val shy = SHY_BASE + SHY_BRIGHT * f.kind.bright
            if (d in NEAR..shy) {
                val push = (shy - d) / shy * FLEE
                nvx += dx / d * push * Game.DT * FLEE_ACCEL
                nvy += dy / d * push * FLEE_UP
            }
        }
        // Back to cruising speed by degrees after a dart.
        nvx += (cruise - nvx) * RELAX
        if (abs(nvx) > kind.speed * MOST_SPEED)
            nvx = kind.speed * MOST_SPEED * if (nvx < 0) -1 else 1
        val ny = (y + nvy * Game.DT).coerceIn(LOWEST, HIGHEST)
        return copy(x = x + nvx * Game.DT, y = ny, vx = nvx, vy = nvy)
    }

    /** Off the pond's edge, beyond coming back. */
    val gone: Boolean
        get() = x < -EDGE || x > Pond.WIDTH + EDGE

    companion object {
        const val SIZE: Float = 0.35f

        /** How long a caught bug takes to be swallowed (drawn pulled into the mouth). */
        const val SWALLOW_TICKS: Long = 12
        const val LOWEST: Float = 2.6f
        const val HIGHEST: Float = 8.6f
        const val EDGE: Float = 1.5f
        private const val WANDER_SPEED = 1.7f
        private const val SETTLE = 2.5f
        private const val NEAR = 0.01f
        private const val SHY_BASE = 0.8f
        private const val SHY_BRIGHT = 2.2f
        private const val FLEE = 1f
        private const val FLEE_ACCEL = 40f
        private const val FLEE_UP = 3f
        private const val RELAX = 0.04f
        private const val MOST_SPEED = 2.5f
    }
}

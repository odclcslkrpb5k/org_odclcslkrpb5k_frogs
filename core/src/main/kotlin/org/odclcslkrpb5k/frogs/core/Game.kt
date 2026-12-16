package org.odclcslkrpb5k.frogs.core

import kotlin.math.abs
import kotlin.math.sqrt

/** A player: the frog they chose, how they play, and whether the computer plays for them. */
data class Player(val kind: FrogKind, val control: Control, val computer: Boolean = false)

/** What a player asks of their frog this tick. */
sealed interface Act {
    /** Easy: leap the fixed arc to the other pad. */
    data object Leap : Act

    /** Aim: launch at this velocity (units a second; clamped to what the frog can manage). */
    data class Launch(val vx: Float, val vy: Float) : Act

    /** Flick the tongue out. */
    data object Lick : Act
}

/**
 * One game, as a value: each [step] is one tick (1/60 s), so the same seed and the same acts always
 * play out the same way. Two frogs on two lily pads; bugs fly across the sky; a tongue that reaches
 * a bug catches it for its [BugKind.points]. The day runs [Day.TICKS], then night: nothing more
 * happens. A computer player's acts come from its [Brain], not the screen.
 */
data class Game(
    val seed: Long,
    val players: List<Player>,
    val frogs: List<Frog>,
    val bugs: List<Bug> = emptyList(),
    val tick: Long = 0,
    val scores: List<Int> = List(players.size) { 0 },
    val catches: List<Int> = List(players.size) { 0 },
    val leaps: List<Int> = List(players.size) { 0 },
    val licks: List<Int> = List(players.size) { 0 },
    val splashes: List<Int> = List(players.size) { 0 },
    val sent: Int = 0,
    val nextBug: Long = FIRST_BUG,
    val brains: List<Brain?> = players.mapIndexed { i, p -> if (p.computer) Brain(i) else null },
) {
    val day: Day
        get() = Day(seed)

    val over: Boolean
        get() = day.night(tick)

    /**
     * Steps the game a tick, with [acts] for the players (one each, or null; ignored for a
     * computer).
     */
    fun step(acts: List<Act?>): Game {
        if (over) return copy(tick = tick + 1)
        val thinking = brains.map { it?.think(this) }
        val asked = players.indices.map { i -> thinking[i]?.second ?: acts.getOrNull(i) }
        var g = copy(brains = brains.mapIndexed { i, b -> thinking[i]?.first ?: b })
        g = g.act(asked).move()
        g = Swarming.step(g)
        return g.catch().copy(tick = tick + 1)
    }

    private fun act(asked: List<Act?>): Game {
        var leapsNow = leaps
        var licksNow = licks
        val now = frogs.mapIndexed { i, f ->
            val before = f
            val after = Jumping.act(f, asked[i], tick, trick(i))
            val auto = players[i].control == Control.EASY && !players[i].computer
            val licked = if (auto) Jumping.autoLick(after, bugs, tick) else after
            if (licked.doing == Doing.LEAPING && before.doing == Doing.SITTING) {
                leapsNow = leapsNow.bump(i)
            }
            if (licked.lickAt != before.lickAt) licksNow = licksNow.bump(i)
            licked
        }
        return copy(frogs = now, leaps = leapsNow, licks = licksNow)
    }

    /**
     * Player [i]'s next leap: a plain hop four times in five, else one of the tricks, at random,
     * the same for the same game and leap (tricks every time were too often).
     */
    private fun trick(i: Int): Trick {
        val n = leaps[i].toLong() * TRICK_SALT
        if (Swarming.unit(seed + i, n) >= TRICKS) return Trick.HOP
        val special = Trick.entries.drop(1)
        val u = Swarming.unit(seed + i, n + 1)
        return special[(u * special.size).toInt().coerceAtMost(special.size - 1)]
    }

    private fun move(): Game {
        var splashed = splashes
        val now = frogs.mapIndexed { i, f ->
            val after = Jumping.move(f, tick)
            if (after.doing == Doing.SWIMMING && f.doing != Doing.SWIMMING)
                splashed = splashed.bump(i)
            after
        }
        return copy(frogs = now, splashes = splashed)
    }

    /** Tongues that reach a bug catch it. */
    private fun catch(): Game {
        var scoresNow = scores
        var catchesNow = catches
        val now = bugs.map { b ->
            if (!b.flying) return@map b
            val by = frogs.indices.firstOrNull { i -> reaches(frogs[i], b) } ?: return@map b
            scoresNow = scoresNow.bump(by, b.kind.points)
            catchesNow = catchesNow.bump(by)
            b.copy(caughtAt = tick, caughtBy = by)
        }
        return copy(bugs = now, scores = scoresNow, catches = catchesNow)
    }

    /** Whether [f]'s tongue, out now (turned with the frog), touches [b]. */
    private fun reaches(f: Frog, b: Bug): Boolean {
        val reach = f.tongue(tick)
        if (reach <= 0f) return false
        val (mx, my) = f.mouth(tick)
        val (wx, wy) = f.tongueWay(tick)
        // The nearest point of the tongue to the bug: along it from the mouth, no farther than its
        // tip.
        val along = ((b.x - mx) * wx + (b.y - my) * wy).coerceIn(0f, reach)
        val dx = b.x - (mx + wx * along)
        val dy = b.y - (my + wy * along)
        return sqrt(dx * dx + dy * dy) < Bug.SIZE + TONGUE_WIDTH
    }

    companion object {
        const val RATE: Int = 60
        const val DT: Float = 1f / RATE
        const val TONGUE_WIDTH: Float = 0.15f
        const val FIRST_BUG: Long = RATE.toLong()
        private const val TRICK_SALT = 7919L

        /** The share of leaps that are tricks. */
        const val TRICKS: Float = 0.2f

        /**
         * A new game: the frogs on their pads (the first player's on the left), facing each other.
         */
        fun start(seed: Long, players: List<Player>): Game {
            require(players.size in 1..2) { "players" }
            val frogs = players.mapIndexed { i, p ->
                val pad = if (i == 0) Pond.LEFT else Pond.RIGHT
                Frog(p.kind, pad.middle, facing = if (i == 0) 1f else -1f)
            }
            return Game(seed, players, frogs)
        }

        private fun List<Int>.bump(i: Int, by: Int = 1): List<Int> = mapIndexed { j, v ->
            if (j == i) v + by else v
        }
    }
}

/** How frogs leap, land, fall in and swim back, and lick. */
object Jumping {
    fun act(f: Frog, a: Act?, tick: Long, trick: Trick = Trick.SPIN): Frog {
        val leapt =
            when (a) {
                Act.Leap -> if (f.doing == Doing.SITTING) leap(f) else f
                is Act.Launch -> if (f.doing == Doing.SITTING) launch(f, a.vx, a.vy) else f
                Act.Lick -> lick(f, tick)
                null -> f
            }
        if (leapt.doing != Doing.LEAPING || f.doing == Doing.LEAPING) return leapt
        // Up and back down to the pads' height: how long the trick has.
        val flight = (2 * leapt.vy / Pond.GRAVITY * Game.RATE).toLong().coerceAtLeast(1)
        return leapt.copy(trick = trick, leapAt = tick, flight = flight)
    }

    /** The fixed arc: to the other pad's middle, as high as the frog leaps. */
    fun leap(f: Frog): Frog {
        val from = Pond.padAt(f.x) ?: Pond.nearest(f.x)
        val to = from.other.middle
        val vy = sqrt(2 * Pond.GRAVITY * f.kind.jump)
        val flight = 2 * vy / Pond.GRAVITY
        val vx = (to - f.x) / flight
        return f.copy(vx = vx, vy = vy, doing = Doing.LEAPING, facing = if (vx < 0) -1f else 1f)
    }

    /** A slingshot launch, no faster than the frog can manage, always at least a little upwards. */
    fun launch(f: Frog, vx: Float, vy: Float): Frog {
        val most = mostSpeed(f.kind)
        val up = maxOf(vy, LEAST_UP)
        val speed = sqrt(vx * vx + up * up)
        val k = if (speed > most) most / speed else 1f
        val nvx = vx * k
        val facing = if (abs(nvx) > TURN) (if (nvx < 0) -1f else 1f) else f.facing
        return f.copy(vx = nvx, vy = up * k, doing = Doing.LEAPING, facing = facing)
    }

    /**
     * Where a launch at ([vx], [vy]) from [f] would carry it: [steps] points, [every] ticks apart,
     * along the same flight it would really take (for the aiming arc on the screen), until it comes
     * down to the pads' height.
     */
    fun path(f: Frog, vx: Float, vy: Float, steps: Int, every: Int): List<Pair<Float, Float>> {
        var w = launch(f, vx, vy)
        val out = mutableListOf<Pair<Float, Float>>()
        var t = 0L
        while (out.size < steps && w.doing == Doing.LEAPING) {
            repeat(every) { w = move(w, t++) }
            out += w.x to w.y
        }
        return out
    }

    /** The fastest launch a frog of [kind] manages: a little more than its leap. */
    fun mostSpeed(kind: FrogKind): Float = sqrt(2 * Pond.GRAVITY * kind.jump) * AIM_REACH

    fun lick(f: Frog, tick: Long): Frog {
        val last = f.lickAt
        if (last != null && tick - last < Frog.LICK_AGAIN) return f
        return f.copy(lickAt = tick)
    }

    /** An easy frog in the air licks by itself when a bug is in front of it, within reach. */
    fun autoLick(f: Frog, bugs: List<Bug>, tick: Long): Frog {
        if (f.doing != Doing.LEAPING) return f
        val near = bugs.any { b ->
            val ahead = (b.x - f.mouthX) * f.facing
            b.flying && ahead in 0f..f.kind.tongue * AUTO_REACH && abs(b.y - f.mouthY) < AUTO_HEIGHT
        }
        return if (near) lick(f, tick) else f
    }

    /** A tick of movement: flying, landing on a pad, falling in, swimming back. */
    fun move(f: Frog, tick: Long): Frog =
        when (f.doing) {
            Doing.SITTING -> f
            Doing.LEAPING -> fly(f, tick)
            Doing.SWIMMING -> swim(f)
        }

    private fun fly(f: Frog, tick: Long): Frog {
        var x = f.x + f.vx * Game.DT
        var vx = f.vx
        // The reeds at the pond's edges stop a frog.
        if (x < EDGE || x > Pond.WIDTH - EDGE) {
            x = x.coerceIn(EDGE, Pond.WIDTH - EDGE)
            vx = 0f
        }
        val vy = f.vy - Pond.GRAVITY * Game.DT
        val y = f.y + vy * Game.DT
        val falling = vy < 0
        val pad = Pond.padAt(x)
        return when {
            falling && y <= Pond.PAD_Y && f.y >= Pond.PAD_Y && pad != null ->
                f.copy(x = x, y = Pond.PAD_Y, vx = 0f, vy = 0f, doing = Doing.SITTING)
            falling && y <= Pond.WATER_Y ->
                f.copy(
                    x = x,
                    y = Pond.WATER_Y,
                    vx = 0f,
                    vy = 0f,
                    doing = Doing.SWIMMING,
                    splashAt = tick,
                )
            else -> f.copy(x = x, y = y, vx = vx, vy = vy)
        }
    }

    /** Swimming to the nearest pad, then climbing back on. */
    private fun swim(f: Frog): Frog {
        val pad = Pond.nearest(f.x)
        val edge = if (f.x < pad.middle) pad.from + CLIMB_IN else pad.to - CLIMB_IN
        val d = edge - f.x
        val step = SWIM * Game.DT
        if (abs(d) <= step) return f.copy(x = edge, y = Pond.PAD_Y, doing = Doing.SITTING)
        return f.copy(x = f.x + step * if (d < 0) -1 else 1, facing = if (d < 0) -1f else 1f)
    }

    private const val LEAST_UP = 2f
    private const val TURN = 0.3f
    private const val AIM_REACH = 1.15f
    private const val AUTO_REACH = 0.9f
    private const val AUTO_HEIGHT = 0.5f
    private const val EDGE = 0.4f
    private const val SWIM = 1.6f
    private const val CLIMB_IN = 0.3f
}
